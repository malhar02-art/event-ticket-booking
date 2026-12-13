package com.incubyte.eventbooking.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AddSeatsRequest(@NotNull @Positive Integer seats) {
}
