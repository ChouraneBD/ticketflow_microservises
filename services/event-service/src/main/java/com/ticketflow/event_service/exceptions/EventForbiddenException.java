package com.ticketflow.event_service.exceptions;

public class EventForbiddenException extends RuntimeException {
    public EventForbiddenException(String message) {
        super(message);
    }
}