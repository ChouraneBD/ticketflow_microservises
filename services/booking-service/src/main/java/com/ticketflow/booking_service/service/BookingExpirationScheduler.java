package com.ticketflow.booking_service.service;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
@Component public class BookingExpirationScheduler {
 private final BookingService service;
 private final InventoryReleaseService releases;
 public BookingExpirationScheduler(BookingService service,InventoryReleaseService releases){this.service=service;this.releases=releases;}
 @Scheduled(fixedDelayString="${booking.expiration.delay-ms:30000}") public void expire(){service.expireDue();releases.retry();}
}
