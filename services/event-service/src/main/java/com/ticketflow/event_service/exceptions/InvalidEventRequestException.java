package com.ticketflow.event_service.exceptions;

public class InvalidEventRequestException extends RuntimeException {
    public InvalidEventRequestException(String message) {
        super(message);
    }
}