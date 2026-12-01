package com.booking.jms;

public class InvalidAuditMessageException extends RuntimeException {
    public InvalidAuditMessageException(String message) {
        super(message);
    }
}
