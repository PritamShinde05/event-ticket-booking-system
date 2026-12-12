package com.incubyte.eventbooking.dto;

import com.incubyte.eventbooking.entity.Booking;
import com.incubyte.eventbooking.entity.Event;
import java.math.BigDecimal;
import java.time.Instant;

public record BookingResponse(
        Long id,
        Long eventId,
        String eventCode,
        String eventName,
        String venue,
        String category,
        Instant eventDateTime,
        Integer tickets,
        BigDecimal unitPriceAtBooking,
        BigDecimal totalPrice,
        Instant bookedAt,
        String status
) {
    public static BookingResponse fromEntity(Booking booking) {
        Event event = booking.getEvent();
        return new BookingResponse(
                booking.getId(),
                event.getId(),
                event.getEventCode(),
                event.getName(),
                event.getVenue(),
                event.getCategory(),
                event.getEventDateTime(),
                booking.getTickets(),
                booking.getUnitPriceAtBooking(),
                booking.getTotalPrice(),
                booking.getBookedAt(),
                booking.getStatus().name()
        );
    }
}