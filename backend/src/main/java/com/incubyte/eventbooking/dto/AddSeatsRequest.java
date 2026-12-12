package com.incubyte.eventbooking.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AddSeatsRequest(
        @NotNull(message = "Number of seats is required")
        @Min(value = 1, message = "Seats to add must be at least 1")
        Integer seats
) {
}