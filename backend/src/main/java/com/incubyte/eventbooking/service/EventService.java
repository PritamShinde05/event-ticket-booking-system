package com.incubyte.eventbooking.service;

import com.incubyte.eventbooking.dto.CreateEventRequest;
import com.incubyte.eventbooking.dto.EventResponse;
import com.incubyte.eventbooking.dto.UpdateEventRequest;
import com.incubyte.eventbooking.repository.BookingRepository;
import com.incubyte.eventbooking.repository.EventRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;
    private final Clock clock;

    public EventService(EventRepository eventRepository, BookingRepository bookingRepository, Clock clock) {
        this.eventRepository = eventRepository;
        this.bookingRepository = bookingRepository;
        this.clock = clock;
    }

    public EventResponse createEvent(CreateEventRequest request) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<EventResponse> getUpcomingEvents() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<EventResponse> searchEvents(
            String name, String venue, String category,
            Instant startDate, Instant endDate,
            BigDecimal minPrice, BigDecimal maxPrice) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public EventResponse updateEvent(Long id, UpdateEventRequest request) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void deleteEvent(Long id) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}