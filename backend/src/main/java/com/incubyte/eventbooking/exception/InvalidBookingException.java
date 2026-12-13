package com.incubyte.eventbooking.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class InvalidBookingException extends ResponseStatusException {
    public InvalidBookingException(String reason) {
        super(HttpStatus.BAD_REQUEST, reason);
    }
}
