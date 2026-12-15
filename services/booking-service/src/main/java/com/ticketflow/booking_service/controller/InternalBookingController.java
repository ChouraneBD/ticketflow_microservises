package com.ticketflow.booking_service.controller;
import com.ticketflow.booking_service.dto.BookingResponse;
import com.ticketflow.booking_service.service.BookingService;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.ticketflow.booking_service.exception.BookingException;
@RestController @RequestMapping("/internal/bookings")
public class InternalBookingController {
 private final BookingService service;
 public InternalBookingController(BookingService service){this.service=service;}
 /** [WAITING FOR DEV 4] AI Assistant/MCP integration is pending; endpoint contract is available here. */
 @GetMapping public org.springframework.data.domain.Page<BookingResponse> list(@RequestParam String customerId,Principal principal,org.springframework.data.domain.Pageable pageable){check(customerId,principal);return service.mine(customerId,pageable);}
 @GetMapping("/{ref}") public BookingResponse get(@PathVariable String ref,@RequestParam String customerId,Principal principal){check(customerId,principal);return service.internal(ref,customerId);}
 private void check(String customer,Principal p){if(p==null||!p.getName().equals(customer))throw new BookingException(HttpStatus.FORBIDDEN,"Customer identity does not match authenticated identity");}
}
