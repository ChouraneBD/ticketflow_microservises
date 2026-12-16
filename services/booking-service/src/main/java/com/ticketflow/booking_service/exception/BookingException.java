package com.ticketflow.booking_service.exception;
import org.springframework.http.HttpStatus;
public class BookingException extends RuntimeException {
 private final HttpStatus status;
 public BookingException(HttpStatus status,String message){super(message);this.status=status;}
 public HttpStatus getStatus(){return status;}
 public static BookingException badRequest(String m){return new BookingException(HttpStatus.BAD_REQUEST,m);}
 public static BookingException conflict(String m){return new BookingException(HttpStatus.CONFLICT,m);}
 public static BookingException unavailable(String m){return new BookingException(HttpStatus.SERVICE_UNAVAILABLE,m);}
}
