package com.ticketflow.booking_service.service;

import com.ticketflow.booking_service.client.InventoryClient;
import com.ticketflow.booking_service.entities.InventoryReleaseTask;
import com.ticketflow.booking_service.repositorys.InventoryReleaseRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryReleaseServiceTest {

    @Mock InventoryReleaseRepository repository;
    @Mock InventoryClient inventoryClient;
    @Mock ObjectMapper objectMapper;

    InventoryReleaseService service;

    @BeforeEach
    void setup() {
        service = new InventoryReleaseService(repository, inventoryClient, objectMapper);
        
        // Make stubbing lenient
        lenient().when(repository.findById(anyString())).thenReturn(Optional.empty());
        lenient().when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        try {
            lenient().when(objectMapper.writeValueAsString(any())).thenReturn("[]");
        } catch (Exception e) {
            // ignore
        }
        lenient().when(inventoryClient.release(anyLong(), any())).thenReturn(java.util.concurrent.CompletableFuture.completedFuture(null));
    }

    @Test
    void queue_newTask_createsAndAttemptsRelease() throws Exception {
        // Given
        String operationId = "expire-BK-123";
        String reference = "BK-123";
        List<InventoryClient.Allocation> allocations = List.of(
                new InventoryClient.Allocation(1L, 10L, 2)
        );
        String json = "[{\"eventId\":1,\"ticketTierId\":10,\"quantity\":2}]";

        when(repository.findById(operationId)).thenReturn(Optional.empty());
        when(repository.save(any(InventoryReleaseTask.class))).thenAnswer(inv -> inv.getArgument(0));
        when(objectMapper.writeValueAsString(allocations)).thenReturn(json);

        // When
        service.queue(operationId, reference, allocations);

        // Then
        verify(repository).findById(operationId);
        verify(repository).save(argThat(task -> 
            task.getOperationId().equals(operationId) &&
            task.getBookingReference().equals(reference) &&
            task.getAllocations().equals(json)
        ));
        verify(inventoryClient).release(anyLong(), any());
    }

    @Test
    void queue_existingTask_reusesAndAttempts() throws Exception {
        // Given
        String operationId = "expire-BK-123";
        String reference = "BK-123";
        List<InventoryClient.Allocation> allocations = List.of(
                new InventoryClient.Allocation(1L, 10L, 2)
        );
        String json = "[{\"eventId\":1,\"ticketTierId\":10,\"quantity\":2}]";

        InventoryReleaseTask existingTask = new InventoryReleaseTask(operationId, reference, json);
        
        when(repository.findById(operationId)).thenReturn(Optional.of(existingTask));
        when(objectMapper.writeValueAsString(allocations)).thenReturn(json);

        // When
        service.queue(operationId, reference, allocations);

        // Then
        verify(repository).findById(operationId);
        verify(repository, never()).save(any());
        verify(inventoryClient).release(anyLong(), any());
    }

    @Test
    void retry_picksUpIncompleteTasks_andRetries() throws Exception {
        // Given
        String json = "[{\"eventId\":1,\"ticketTierId\":10,\"quantity\":2}]";
        InventoryReleaseTask task = new InventoryReleaseTask("expire-BK-123", "BK-123", json);
        // Task not completed yet

        when(repository.findByCompletedAtIsNullOrderByCreatedAtAsc(any()))
                .thenReturn(List.of(task));
        when(objectMapper.readValue(json, InventoryClient.Allocation[].class))
                .thenReturn(new InventoryClient.Allocation[]{new InventoryClient.Allocation(1L, 10L, 2)});

        // When
        service.retry();

        // Then
        verify(repository).findByCompletedAtIsNullOrderByCreatedAtAsc(any());
        verify(inventoryClient).release(anyLong(), any());
    }
}
