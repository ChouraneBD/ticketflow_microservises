package com.ticketflow.event_service.config;

import com.ticketflow.event_service.entities.*;
import com.ticketflow.event_service.repositories.CategoryRepository;
import com.ticketflow.event_service.repositories.EventRepository;
import com.ticketflow.event_service.repositories.VenueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
@Profile("standalone")
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final VenueRepository venueRepository;
    private final CategoryRepository categoryRepository;
    private final EventRepository eventRepository;

    @Override
    public void run(String... args) {
        if (eventRepository.count() > 0) {
            return;
        }

        Venue venue = venueRepository.save(Venue.builder()
                .name("Complexe Mohammed V")
                .city("Casablanca")
                .address("Boulevard Zerktouni, Casablanca")
                .maxCapacity(5000)
                .build());

        Category concertCategory = categoryRepository.save(Category.builder()
                .name("Concert")
                .slug("concert")
                .build());

        categoryRepository.save(Category.builder()
                .name("Tech Conference")
                .slug("tech-conference")
                .build());

        Event demoEvent = Event.builder()
                .title("Casablanca Summer Festival")
                .summary("Live music festival in central Casablanca")
                .description("Full evening lineup featuring local and international artists.")
                .organizerId("org-demo-1")
                .startDate(Instant.now().plus(14, ChronoUnit.DAYS))
                .endDate(Instant.now().plus(14, ChronoUnit.DAYS).plus(5, ChronoUnit.HOURS))
                .modalities("Doors open at 18:00. ID required at entrance.")
                .status(EventStatus.PUBLISHED)
                .venue(venue)
                .category(concertCategory)
                .build();

        demoEvent.addTicketTier(TicketTier.builder()
                .name("Standard")
                .unitPrice(new BigDecimal("250.00"))
                .currency("MAD")
                .totalCapacity(1000)
                .availableCapacity(1000)
                .maxPerOrder(6)
                .build());

        demoEvent.addTicketTier(TicketTier.builder()
                .name("VIP")
                .unitPrice(new BigDecimal("600.00"))
                .currency("MAD")
                .totalCapacity(150)
                .availableCapacity(150)
                .maxPerOrder(4)
                .build());

        eventRepository.save(demoEvent);
    }
}