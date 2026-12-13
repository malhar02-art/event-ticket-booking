package com.incubyte.eventbooking.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventRequest(
        @NotBlank @Size(max = 64) String eventCode,
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 255) String venue,
        @NotBlank @Size(max = 100) String category,
        @NotNull LocalDateTime startsAt,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal ticketPrice,
        @NotNull @PositiveOrZero Integer availableSeats) {
    public EventRequest {
        eventCode = strip(eventCode);
        name = strip(name);
        venue = strip(venue);
        category = strip(category);
    }

    private static String strip(String value) {
        return value == null ? null : value.strip();
    }
}
