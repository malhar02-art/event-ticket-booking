package com.incubyte.eventbooking.dto.response;

import com.incubyte.eventbooking.enums.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookingResponse(Long id, Long eventId, String eventName, LocalDateTime startsAt,
                              int tickets, BigDecimal totalPrice, LocalDateTime bookedAt, BookingStatus status) {
}
