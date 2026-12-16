package com.ticketflow.booking_service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketflow.booking_service.client.InventoryClient;
import com.ticketflow.booking_service.entities.InventoryReleaseTask;
import com.ticketflow.booking_service.repositorys.InventoryReleaseRepository;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryReleaseService {

    private final InventoryReleaseRepository repository;
    private final InventoryClient inventoryClient;
    private final ObjectMapper mapper;

    public InventoryReleaseService(InventoryReleaseRepository repository, 
                                   InventoryClient inventoryClient, 
                                   ObjectMapper mapper) {
        this.repository = repository;
        this.inventoryClient = inventoryClient;
        this.mapper = mapper;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void queue(String operation, String reference, List<InventoryClient.Allocation> allocations) {
        try {
            String json = mapper.writeValueAsString(allocations);
            InventoryReleaseTask task = repository.findById(operation)
                    .orElseGet(() -> repository.save(new InventoryReleaseTask(operation, reference, json)));
            attempt(task, allocations);
        } catch (Exception ignored) {
            // Log but don't fail - the retry mechanism will pick it up
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void retry() {
        for (InventoryReleaseTask task : repository.findByCompletedAtIsNullOrderByCreatedAtAsc(PageRequest.of(0, 50))) {
            try {
                List<InventoryClient.Allocation> allocations = Arrays.asList(
                        mapper.readValue(task.getAllocations(), InventoryClient.Allocation[].class));
                attempt(task, allocations);
            } catch (Exception ignored) {
                task.failed();
            }
        }
    }

    private void attempt(InventoryReleaseTask task, List<InventoryClient.Allocation> allocations) {
        if (task.getCompletedAt() != null) {
            return;
        }
        try {
            // Group by eventId and release per event
            Map<Long, List<InventoryClient.Allocation>> byEvent = allocations.stream()
                    .collect(java.util.stream.Collectors.groupingBy(InventoryClient.Allocation::eventId));

            for (Map.Entry<Long, List<InventoryClient.Allocation>> entry : byEvent.entrySet()) {
                InventoryClient.ReleaseRequest request = new InventoryClient.ReleaseRequest(task.getOperationId(), entry.getValue());
                inventoryClient.release(entry.getKey(), request).join();
            }
            
            task.complete();
        } catch (Exception failure) {
            task.failed();
        }
    }
}
