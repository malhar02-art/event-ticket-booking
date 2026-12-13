package com.incubyte.eventbooking.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventResponse(Long id, String eventCode, String name, String venue, String category,
                            LocalDateTime startsAt, BigDecimal ticketPrice, int availableSeats) {
}
