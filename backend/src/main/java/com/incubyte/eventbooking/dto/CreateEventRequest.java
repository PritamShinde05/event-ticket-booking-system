package com.incubyte.eventbooking.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

public record CreateEventRequest(
        @NotBlank(message = "Event code is required")
        @Size(max = 50, message = "Event code must not exceed 50 characters")
        String eventCode,

        @NotBlank(message = "Event name is required")
        @Size(max = 150, message = "Event name must not exceed 150 characters")
        String name,

        @NotBlank(message = "Venue is required")
        @Size(max = 150, message = "Venue must not exceed 150 characters")
        String venue,

        @NotBlank(message = "Category is required")
        @Size(max = 50, message = "Category must not exceed 50 characters")
        String category,

        @NotNull(message = "Event date and time is required")
        @Future(message = "Event date and time must be in the future")
        Instant eventDateTime,

        @NotNull(message = "Ticket price is required")
        @DecimalMin(value = "0.00", message = "Ticket price cannot be negative")
        BigDecimal ticketPrice,

        @NotNull(message = "Seats available is required")
        @Min(value = 1, message = "Seats available must be at least 1")
        Integer seatsAvailable
) {
}