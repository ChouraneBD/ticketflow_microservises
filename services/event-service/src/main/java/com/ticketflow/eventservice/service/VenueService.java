package com.ticketflow.eventservice.service;

import com.ticketflow.eventservice.dto.request.VenueRequest;
import com.ticketflow.eventservice.entities.Venue;
import com.ticketflow.eventservice.exceptions.BusinessException;
import com.ticketflow.eventservice.exceptions.ResourceNotFoundException;
import com.ticketflow.eventservice.repos.EventRepo;
import com.ticketflow.eventservice.repos.VenueRepo;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class VenueService {

    private final VenueRepo venueRepo;
    private final EventRepo eventRepo;

    public VenueService(VenueRepo venueRepo, EventRepo eventRepo) {
        this.venueRepo = venueRepo;
        this.eventRepo = eventRepo;
    }

    @Transactional(readOnly = true)
    public List<Venue> list() {
        return venueRepo.findAll();
    }

    @Transactional(readOnly = true)
    public Venue get(Long id) {
        return venueRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Venue", id));
    }

    public Venue create(VenueRequest request) {
        return venueRepo.save(new Venue(request.name().trim(), request.address().trim(), request.city().trim(),
                request.country().trim(), request.description(), request.capacity()));
    }

    public Venue update(Long id, VenueRequest request) {
        Venue venue = get(id);
        if (request.capacity() < eventRepo.findMaximumCapacityForVenue(id)) {
            throw new BusinessException("Venue capacity cannot be lower than the capacity of an existing event");
        }
        venue.update(request.name().trim(), request.address().trim(), request.city().trim(),
                request.country().trim(), request.description(), request.capacity());
        return venue;
    }

    public void delete(Long id) {
        Venue venue = get(id);
        if (eventRepo.existsByVenueId(id)) {
            throw new BusinessException("A venue used by an event cannot be deleted");
        }
        venueRepo.delete(venue);
    }
}
