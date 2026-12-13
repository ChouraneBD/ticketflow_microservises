package com.ticketflow.event_service.config;

import com.ticketflow.event_service.entities.Category;
import com.ticketflow.event_service.entities.Event;
import com.ticketflow.event_service.entities.EventStatus;
import com.ticketflow.event_service.entities.TicketTier;
import com.ticketflow.event_service.entities.Venue;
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
import java.util.List;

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

        Venue casablancaArena = venueRepository.save(Venue.builder()
                .name("Complexe Mohammed V")
                .city("Casablanca")
                .address("Boulevard de Bourgogne, Casablanca")
                .maxCapacity(5000)
                .build());

        Venue rabatCenter = venueRepository.save(Venue.builder()
                .name("Palais des Congrès")
                .city("Rabat")
                .address("Avenue Mohammed VI, Rabat")
                .maxCapacity(1200)
                .build());

        Category concertCategory = categoryRepository.save(Category.builder()
                .name("Concert")
                .slug("concert")
                .build());

        Category techCategory = categoryRepository.save(Category.builder()
                .name("Tech Conference")
                .slug("tech-conference")
                .build());

        Instant now = Instant.now();

        // Event 1: PUBLISHED (Concert in Casablanca, 250 - 600 MAD)
        Event summerFestival = Event.builder()
                .title("Casablanca Summer Festival")
                .summary("Live music festival featuring top Moroccan and international artists")
                .description("Full evening outdoor concert with two stages, food village, and VIP lounge access.")
                .organizerId("org-demo-1")
                .startDate(now.plus(10, ChronoUnit.DAYS))
                .endDate(now.plus(10, ChronoUnit.DAYS).plus(5, ChronoUnit.HOURS))
                .modalities("Doors open 2 hours before showtime. Valid QR ticket required at entry.")
                .status(EventStatus.PUBLISHED)
                .venue(casablancaArena)
                .category(concertCategory)
                .build();

        summerFestival.getTicketTiers().addAll(List.of(
                TicketTier.builder()
                        .name("Standard")
                        .unitPrice(new BigDecimal("250.00"))
                        .currency("MAD")
                        .totalCapacity(300)
                        .availableCapacity(300)
                        .maxPerOrder(6)
                        .event(summerFestival)
                        .build(),
                TicketTier.builder()
                        .name("VIP")
                        .unitPrice(new BigDecimal("600.00"))
                        .currency("MAD")
                        .totalCapacity(50)
                        .availableCapacity(50)
                        .maxPerOrder(4)
                        .event(summerFestival)
                        .build()
        ));

        // Event 2: PUBLISHED (Tech Conference in Rabat, 150 - 400 MAD)
        Event cloudSummit = Event.builder()
                .title("Morocco Cloud & DevOps Summit")
                .summary("Hands-on engineering talks on Kubernetes, Spring Cloud, and AI agents")
                .description("Full-day conference with architecture workshops, live demos, and networking.")
                .organizerId("org-demo-1")
                .startDate(now.plus(20, ChronoUnit.DAYS))
                .endDate(now.plus(20, ChronoUnit.DAYS).plus(8, ChronoUnit.HOURS))
                .modalities("Badge pickup starts at 08:30 AM.")
                .status(EventStatus.PUBLISHED)
                .venue(rabatCenter)
                .category(techCategory)
                .build();

        cloudSummit.getTicketTiers().addAll(List.of(
                TicketTier.builder()
                        .name("Student Pass")
                        .unitPrice(new BigDecimal("150.00"))
                        .currency("MAD")
                        .totalCapacity(200)
                        .availableCapacity(200)
                        .maxPerOrder(2)
                        .event(cloudSummit)
                        .build(),
                TicketTier.builder()
                        .name("Pro Pass")
                        .unitPrice(new BigDecimal("400.00"))
                        .currency("MAD")
                        .totalCapacity(100)
                        .availableCapacity(100)
                        .maxPerOrder(5)
                        .event(cloudSummit)
                        .build()
        ));

        // Event 3: DRAFT (Must NEVER appear in public search or GET /api/v1/events/3)
        Event secretDraft = Event.builder()
                .title("Unreleased Secret Gala")
                .summary("Internal draft event not yet published")
                .description("Draft event used to verify public catalog visibility rules.")
                .organizerId("org-demo-2")
                .startDate(now.plus(30, ChronoUnit.DAYS))
                .endDate(now.plus(30, ChronoUnit.DAYS).plus(4, ChronoUnit.HOURS))
                .modalities("Invitation only.")
                .status(EventStatus.DRAFT)
                .venue(rabatCenter)
                .category(concertCategory)
                .build();

        secretDraft.getTicketTiers().add(
                TicketTier.builder()
                        .name("Gala Seat")
                        .unitPrice(new BigDecimal("1000.00"))
                        .currency("MAD")
                        .totalCapacity(40)
                        .availableCapacity(40)
                        .maxPerOrder(2)
                        .event(secretDraft)
                        .build()
        );

        eventRepository.saveAll(List.of(summerFestival, cloudSummit, secretDraft));
    }
}