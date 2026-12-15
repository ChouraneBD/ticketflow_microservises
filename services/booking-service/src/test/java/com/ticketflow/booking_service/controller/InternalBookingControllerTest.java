package com.ticketflow.booking_service.controller;

import com.ticketflow.booking_service.dto.BookingResponse;
import com.ticketflow.booking_service.service.BookingService;
import com.ticketflow.booking_service.exception.BookingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@org.mockito.junit.jupiter.MockitoSettings(strictness = Strictness.LENIENT)
class InternalBookingControllerTest {

    @Mock BookingService bookingService;
    @Mock Authentication authentication;
    @Mock SecurityContext securityContext;

    InternalBookingController controller;

    @BeforeEach
    void setup() {
        controller = new InternalBookingController(bookingService);
        SecurityContextHolder.setContext(securityContext);
    }

    @Test
    void list_validCustomerIdMatchingAuth_returnsBookings() {
        // Given
        String customerId = "customer-123";
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getName()).thenReturn(customerId);
        
        BookingResponse booking1 = new BookingResponse("BK-1", customerId, null, BigDecimal.ZERO, "MAD", Instant.now(), Instant.now(), List.of());
        BookingResponse booking2 = new BookingResponse("BK-2", customerId, null, BigDecimal.ZERO, "MAD", Instant.now(), Instant.now(), List.of());
        Page<BookingResponse> page = new PageImpl<>(List.of(booking1, booking2));
        
        when(bookingService.mine(customerId, PageRequest.of(0, 20))).thenReturn(page);

        // When
        Page<BookingResponse> response = controller.list(customerId, authentication, PageRequest.of(0, 20));

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getContent()).hasSize(2);
    }

    @Test
    void list_customerIdMismatchAuth_throwsForbidden() {
        // Given
        String customerId = "customer-123";
        String differentCustomer = "customer-456";
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getName()).thenReturn(differentCustomer);

        // When/Then
        assertThatThrownBy(() -> controller.list(customerId, authentication, PageRequest.of(0, 20)))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Customer identity does not match authenticated identity");
        
        verify(bookingService, never()).mine(anyString(), any());
    }

    @Test
    void list_nullAuth_throwsForbidden() {
        // Given
        String customerId = "customer-123";
        when(securityContext.getAuthentication()).thenReturn(null);

        // When/Then
        assertThatThrownBy(() -> controller.list(customerId, null, PageRequest.of(0, 20)))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Customer identity does not match authenticated identity");
    }

    @Test
    void get_validCustomerIdMatchingAuth_returnsBooking() {
        // Given
        String customerId = "customer-123";
        String ref = "BK-123";
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getName()).thenReturn(customerId);
        
        BookingResponse booking = new BookingResponse(ref, customerId, null, BigDecimal.ZERO, "MAD", Instant.now(), Instant.now(), List.of());
        when(bookingService.internal(ref, customerId)).thenReturn(booking);

        // When
        BookingResponse response = controller.get(ref, customerId, authentication);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.reference()).isEqualTo(ref);
    }

    @Test
    void get_customerIdMismatchAuth_throwsForbidden() {
        // Given
        String customerId = "customer-123";
        String differentCustomer = "customer-456";
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getName()).thenReturn(differentCustomer);

        // When/Then
        assertThatThrownBy(() -> controller.get("BK-123", customerId, authentication))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Customer identity does not match authenticated identity");
        
        verify(bookingService, never()).internal(anyString(), anyString());
    }

    @Test
    void get_nullAuth_throwsForbidden() {
        // Given
        String customerId = "customer-123";
        when(securityContext.getAuthentication()).thenReturn(null);

        // When/Then
        assertThatThrownBy(() -> controller.get("BK-123", customerId, null))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("Customer identity does not match authenticated identity");
    }
}
