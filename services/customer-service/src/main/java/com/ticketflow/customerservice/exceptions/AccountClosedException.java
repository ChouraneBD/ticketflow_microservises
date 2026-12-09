package com.ticketflow.customerservice.exceptions;

public class AccountClosedException extends RuntimeException {
    public AccountClosedException() {
        super("This customer account has been closed");
    }
}