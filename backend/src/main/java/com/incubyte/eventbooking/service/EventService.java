package com.incubyte.eventbooking.service;

import com.incubyte.eventbooking.dto.CreateEventRequest;
import com.incubyte.eventbooking.dto.EventResponse;
import com.incubyte.eventbooking.dto.UpdateEventRequest;
import com.incubyte.eventbooking.entity.Event;
import com.incubyte.eventbooking.exception.BusinessRuleException;
import com.incubyte.eventbooking.exception.DuplicateResourceException;
import com.incubyte.eventbooking.exception.ResourceNotFoundException;
import com.incubyte.eventbooking.repository.BookingRepository;
import com.incubyte.eventbooking.repository.EventRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    @Transactional
    public EventResponse createEvent(CreateEventRequest request) {
        String normalizedCode = request.eventCode().trim().toUpperCase();
        if (eventRepository.existsByEventCodeIgnoreCase(normalizedCode)) {
            throw new DuplicateResourceException("Event code already exists: " + normalizedCode);
        }

        if (!request.eventDateTime().isAfter(Instant.now(clock))) {
            throw new BusinessRuleException("Event date and time must be in the future.");
        }

        Event event = new Event(
                normalizedCode,
                request.name().trim(),
                request.venue().trim(),
                request.category().trim(),
                request.eventDateTime(),
                request.ticketPrice(),
                request.seatsAvailable()
        );

        Event saved = eventRepository.save(event);
        return EventResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<EventResponse> getUpcomingEvents() {
        return eventRepository.findByEventDateTimeAfterOrderByEventDateTimeAsc(Instant.now(clock))
                .stream()
                .map(EventResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EventResponse> searchEvents(
            String name, String venue, String category,
            Instant startDate, Instant endDate,
            BigDecimal minPrice, BigDecimal maxPrice) {

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BusinessRuleException("Start date cannot be after end date.");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BusinessRuleException("Minimum price cannot exceed maximum price.");
        }

        return eventRepository.searchEvents(
                        normalizeBlank(name),
                        normalizeBlank(venue),
                        normalizeBlank(category),
                        startDate,
                        endDate,
                        minPrice,
                        maxPrice
                )
                .stream()
                .map(EventResponse::fromEntity)
                .toList();
    }

    @Transactional
    public EventResponse updateEvent(Long id, UpdateEventRequest request) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));

        String normalizedCode = request.eventCode().trim().toUpperCase();
        if (eventRepository.existsByEventCodeIgnoreCaseAndIdNot(normalizedCode, id)) {
            throw new DuplicateResourceException("Event code already exists: " + normalizedCode);
        }

        event.setEventCode(normalizedCode);
        event.setName(request.name().trim());
        event.setVenue(request.venue().trim());
        event.setCategory(request.category().trim());
        event.setEventDateTime(request.eventDateTime());
        event.setTicketPrice(request.ticketPrice());
        event.setSeatsAvailable(request.seatsAvailable());

        Event updated = eventRepository.save(event);
        return EventResponse.fromEntity(updated);
    }

    @Transactional
    public void deleteEvent(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));

        if (bookingRepository.existsByEventId(id)) {
            throw new BusinessRuleException("Cannot delete event with existing bookings.");
        }

        eventRepository.delete(event);
    }

    private String normalizeBlank(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
}