package com.incubyte.eventbooking.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class DuplicateEventCodeException extends ResponseStatusException {
    public DuplicateEventCodeException() {
        super(HttpStatus.CONFLICT, "Event code already exists");
    }
}
