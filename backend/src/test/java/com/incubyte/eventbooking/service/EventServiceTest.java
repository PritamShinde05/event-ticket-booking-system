package com.incubyte.eventbooking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-15T10:00:00Z");

    @Mock
    private EventRepository eventRepository;

    @Mock
    private BookingRepository bookingRepository;

    private EventService eventService;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        eventService = new EventService(eventRepository, bookingRepository, fixedClock);
    }

    @Test
    void createEvent_uniqueEventCode_savesAndReturnsEventResponse() {
        Instant eventTime = FIXED_NOW.plus(5, ChronoUnit.DAYS);
        CreateEventRequest request = new CreateEventRequest(
                "CONF-2026", "Java Summit", "Pune Hall", "conference",
                eventTime, new BigDecimal("499.00"), 120
        );

        when(eventRepository.existsByEventCodeIgnoreCase("CONF-2026")).thenReturn(false);
        when(eventRepository.save(any(Event.class))).thenAnswer(inv -> {
            Event saved = inv.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        EventResponse response = eventService.createEvent(request);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.eventCode()).isEqualTo("CONF-2026");
        assertThat(response.name()).isEqualTo("Java Summit");
        assertThat(response.seatsAvailable()).isEqualTo(120);
    }

    @Test
    void createEvent_duplicateEventCode_throwsDuplicateResourceException() {
        CreateEventRequest request = new CreateEventRequest(
                "CONF-2026", "Duplicate Summit", "Mumbai", "conference",
                FIXED_NOW.plus(2, ChronoUnit.DAYS), new BigDecimal("299.00"), 50
        );

        when(eventRepository.existsByEventCodeIgnoreCase("CONF-2026")).thenReturn(true);

        assertThatThrownBy(() -> eventService.createEvent(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("CONF-2026");

        verify(eventRepository, never()).save(any());
    }

    @Test
    void updateEvent_duplicateCodeBelongingToAnotherEvent_throwsDuplicateResourceException() {
        Event existing = new Event("OLD-CODE", "Old Name", "Venue A", "concert",
                FIXED_NOW.plus(3, ChronoUnit.DAYS), new BigDecimal("100.00"), 40);
        existing.setId(1L);

        UpdateEventRequest request = new UpdateEventRequest(
                "TAKEN-CODE", "Updated Name", "Venue A", "concert",
                FIXED_NOW.plus(3, ChronoUnit.DAYS), new BigDecimal("150.00"), 40
        );

        when(eventRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(eventRepository.existsByEventCodeIgnoreCaseAndIdNot("TAKEN-CODE", 1L)).thenReturn(true);

        assertThatThrownBy(() -> eventService.updateEvent(1L, request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("TAKEN-CODE");

        verify(eventRepository, never()).save(any());
    }

    @Test
    void updateEvent_sameEventCodeOnSameEvent_succeeds() {
        Event existing = new Event("SAME-CODE", "Old Name", "Venue A", "concert",
                FIXED_NOW.plus(3, ChronoUnit.DAYS), new BigDecimal("100.00"), 40);
        existing.setId(1L);

        UpdateEventRequest request = new UpdateEventRequest(
                "SAME-CODE", "New Name", "Venue B", "concert",
                FIXED_NOW.plus(4, ChronoUnit.DAYS), new BigDecimal("120.00"), 60
        );

        when(eventRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(eventRepository.existsByEventCodeIgnoreCaseAndIdNot("SAME-CODE", 1L)).thenReturn(false);
        when(eventRepository.save(any(Event.class))).thenAnswer(inv -> inv.getArgument(0));

        EventResponse response = eventService.updateEvent(1L, request);

        assertThat(response.name()).isEqualTo("New Name");
        assertThat(response.venue()).isEqualTo("Venue B");
        assertThat(response.seatsAvailable()).isEqualTo(60);
    }

    @Test
    void deleteEvent_existingEventWithoutBookings_deletesEvent() {
        Event existing = new Event("DEL-1", "Test Event", "Venue", "sports",
                FIXED_NOW.plus(1, ChronoUnit.DAYS), new BigDecimal("50.00"), 10);
        existing.setId(7L);

        when(eventRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(bookingRepository.existsByEventId(7L)).thenReturn(false);

        eventService.deleteEvent(7L);

        verify(eventRepository).delete(existing);
    }

    @Test
    void deleteEvent_eventWithExistingBookings_throwsBusinessRuleException() {
        Event existing = new Event("DEL-2", "Booked Event", "Venue", "sports",
                FIXED_NOW.plus(1, ChronoUnit.DAYS), new BigDecimal("50.00"), 10);
        existing.setId(8L);

        when(eventRepository.findById(8L)).thenReturn(Optional.of(existing));
        when(bookingRepository.existsByEventId(8L)).thenReturn(true);

        assertThatThrownBy(() -> eventService.deleteEvent(8L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("existing bookings");

        verify(eventRepository, never()).delete(any());
    }

    @Test
    void deleteEvent_nonExistentEvent_throwsResourceNotFoundException() {
        when(eventRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventService.deleteEvent(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getUpcomingEvents_queriesOnlyEventsAfterCurrentClockTime() {
        Event futureEvent = new Event("FUT-1", "Rock Night", "Arena", "concert",
                FIXED_NOW.plus(2, ChronoUnit.HOURS), new BigDecimal("75.00"), 200);
        futureEvent.setId(3L);

        when(eventRepository.findByEventDateTimeAfterOrderByEventDateTimeAsc(FIXED_NOW))
                .thenReturn(List.of(futureEvent));

        List<EventResponse> results = eventService.getUpcomingEvents();

        assertThat(results).hasSize(1);
        assertThat(results.get(0).eventCode()).isEqualTo("FUT-1");
        verify(eventRepository).findByEventDateTimeAfterOrderByEventDateTimeAsc(FIXED_NOW);
    }

    @Test
    void searchEvents_passesNormalizedFilterCriteriaToRepository() {
        Event match = new Event("SPT-1", "Derby Match", "Stadium", "sports",
                FIXED_NOW.plus(1, ChronoUnit.DAYS), new BigDecimal("80.00"), 100);
        match.setId(4L);

        Instant start = FIXED_NOW;
        Instant end = FIXED_NOW.plus(7, ChronoUnit.DAYS);
        BigDecimal minPrice = new BigDecimal("50.00");
        BigDecimal maxPrice = new BigDecimal("100.00");

        when(eventRepository.searchEvents("Derby", null, "sports", start, end, minPrice, maxPrice))
                .thenReturn(List.of(match));

        List<EventResponse> results = eventService.searchEvents(
                "  Derby ", "   ", "sports", start, end, minPrice, maxPrice
        );

        assertThat(results).hasSize(1);
        assertThat(results.get(0).name()).isEqualTo("Derby Match");
    }
}