package com.incubyte.eventbooking.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EventSearch(String name, String venue, String category, LocalDate from, LocalDate to,
                          BigDecimal minPrice, BigDecimal maxPrice) {
}
