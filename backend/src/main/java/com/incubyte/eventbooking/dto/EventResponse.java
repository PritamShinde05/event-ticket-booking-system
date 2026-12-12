package com.incubyte.eventbooking.dto;

import com.incubyte.eventbooking.entity.Event;
import java.math.BigDecimal;
import java.time.Instant;

public record EventResponse(
        Long id,
        String eventCode,
        String name,
        String venue,
        String category,
        Instant eventDateTime,
        BigDecimal ticketPrice,
        Integer seatsAvailable
) {
    public static EventResponse fromEntity(Event event) {
        return new EventResponse(
                event.getId(),
                event.getEventCode(),
                event.getName(),
                event.getVenue(),
                event.getCategory(),
                event.getEventDateTime(),
                event.getTicketPrice(),
                event.getSeatsAvailable()
        );
    }
}