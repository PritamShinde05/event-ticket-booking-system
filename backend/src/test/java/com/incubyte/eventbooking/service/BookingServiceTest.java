package com.incubyte.eventbooking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.incubyte.eventbooking.dto.AddSeatsRequest;
import com.incubyte.eventbooking.dto.BookTicketsRequest;
import com.incubyte.eventbooking.dto.BookingResponse;
import com.incubyte.eventbooking.dto.EventResponse;
import com.incubyte.eventbooking.entity.Booking;
import com.incubyte.eventbooking.entity.BookingStatus;
import com.incubyte.eventbooking.entity.Event;
import com.incubyte.eventbooking.entity.Role;
import com.incubyte.eventbooking.entity.User;
import com.incubyte.eventbooking.exception.BusinessRuleException;
import com.incubyte.eventbooking.exception.ResourceNotFoundException;
import com.incubyte.eventbooking.exception.UnauthorizedActionException;
import com.incubyte.eventbooking.repository.BookingRepository;
import com.incubyte.eventbooking.repository.EventRepository;
import com.incubyte.eventbooking.repository.UserRepository;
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
class BookingServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-15T10:00:00Z");

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private UserRepository userRepository;

    private BookingService bookingService;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        bookingService = new BookingService(bookingRepository, eventRepository, userRepository, fixedClock);
    }

    private User createUser(Long id, String email) {
        User user = new User("Test User", email, "hashed", Role.USER);
        user.setId(id);
        return user;
    }

    private Event createUpcomingEvent(Long id, int seatsAvailable, String price) {
        Event event = new Event(
                "EVT-101", "Symphony Night", "Grand Hall", "concert",
                FIXED_NOW.plus(2, ChronoUnit.DAYS), new BigDecimal(price), seatsAvailable
        );
        event.setId(id);
        return event;
    }

    @Test
    void bookTickets_validMultipleTickets_reducesSeatsCalculatesTotalAndPersistsBooking() {
        User user = createUser(1L, "user@example.com");
        Event event = createUpcomingEvent(10L, 20, "150.50");

        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId(500L);
            b.setBookedAt(FIXED_NOW);
            return b;
        });

        BookingResponse response = bookingService.bookTickets(10L, new BookTicketsRequest(3), "user@example.com");

        assertThat(event.getSeatsAvailable()).isEqualTo(17);
        assertThat(response.id()).isEqualTo(500L);
        assertThat(response.tickets()).isEqualTo(3);
        assertThat(response.unitPriceAtBooking()).isEqualByComparingTo("150.50");
        assertThat(response.totalPrice()).isEqualByComparingTo("451.50");
        assertThat(response.status()).isEqualTo("CONFIRMED");
        verify(bookingRepository).save(any(Booking.class));
    }

    @Test
    void bookTickets_zeroOrNegativeTickets_throwsBusinessRuleExceptionWithoutChangingSeats() {
        User user = createUser(1L, "user@example.com");
        Event event = createUpcomingEvent(10L, 20, "100.00");

        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> bookingService.bookTickets(10L, new BookTicketsRequest(0), "user@example.com"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("at least 1");

        assertThat(event.getSeatsAvailable()).isEqualTo(20);
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void bookTickets_moreThanAvailableSeats_throwsBusinessRuleExceptionWithoutChangingSeats() {
        User user = createUser(1L, "user@example.com");
        Event event = createUpcomingEvent(10L, 4, "100.00");

        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> bookingService.bookTickets(10L, new BookTicketsRequest(5), "user@example.com"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("available");

        assertThat(event.getSeatsAvailable()).isEqualTo(4);
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void bookTickets_soldOutEvent_throwsBusinessRuleException() {
        User user = createUser(1L, "user@example.com");
        Event event = createUpcomingEvent(10L, 0, "100.00");

        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> bookingService.bookTickets(10L, new BookTicketsRequest(1), "user@example.com"))
                .isInstanceOf(BusinessRuleException.class);

        verify(bookingRepository, never()).save(any());
    }

    @Test
    void bookTickets_pastOrAlreadyStartedEvent_throwsBusinessRuleException() {
        User user = createUser(1L, "user@example.com");
        Event pastEvent = new Event(
                "PAST-1", "Old Concert", "Hall", "concert",
                FIXED_NOW.minus(1, ChronoUnit.SECONDS), new BigDecimal("100.00"), 15
        );
        pastEvent.setId(11L);

        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(eventRepository.findByIdForUpdate(11L)).thenReturn(Optional.of(pastEvent));

        assertThatThrownBy(() -> bookingService.bookTickets(11L, new BookTicketsRequest(2), "user@example.com"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already started");

        assertThat(pastEvent.getSeatsAvailable()).isEqualTo(15);
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void addSeats_validSeatCount_increasesSeatsAvailable() {
        Event event = createUpcomingEvent(10L, 30, "100.00");
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event));
        when(eventRepository.save(any(Event.class))).thenAnswer(inv -> inv.getArgument(0));

        EventResponse updated = bookingService.addSeats(10L, new AddSeatsRequest(50));

        assertThat(updated.seatsAvailable()).isEqualTo(80);
    }

    @Test
    void addSeats_zeroOrNegativeSeats_throwsBusinessRuleException() {
        Event event = createUpcomingEvent(10L, 30, "100.00");
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> bookingService.addSeats(10L, new AddSeatsRequest(0)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("at least 1");

        assertThat(event.getSeatsAvailable()).isEqualTo(30);
    }

    @Test
    void getUserBookings_returnsBookingsForAuthenticatedUser() {
        User user = createUser(1L, "user@example.com");
        Event event = createUpcomingEvent(10L, 18, "200.00");
        Booking booking = new Booking(user, event, 2, new BigDecimal("200.00"), new BigDecimal("400.00"));
        booking.setId(99L);
        booking.setBookedAt(FIXED_NOW);

        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(bookingRepository.findByUserIdWithEventAndUser(1L)).thenReturn(List.of(booking));

        List<BookingResponse> responses = bookingService.getUserBookings("user@example.com");

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).id()).isEqualTo(99L);
        assertThat(responses.get(0).totalPrice()).isEqualByComparingTo("400.00");
    }

    @Test
    void cancelBooking_byOwnerBeforeEventStart_marksCancelledAndRestoresSeats() {
        User owner = createUser(1L, "owner@example.com");
        Event event = createUpcomingEvent(10L, 12, "100.00");
        Booking booking = new Booking(owner, event, 3, new BigDecimal("100.00"), new BigDecimal("300.00"));
        booking.setId(77L);
        booking.setBookedAt(FIXED_NOW.minus(1, ChronoUnit.HOURS));

        when(bookingRepository.findByIdWithEventAndUser(77L)).thenReturn(Optional.of(booking));
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        BookingResponse response = bookingService.cancelBooking(77L, "owner@example.com");

        assertThat(response.status()).isEqualTo("CANCELLED");
        assertThat(event.getSeatsAvailable()).isEqualTo(15);
    }

    @Test
    void cancelBooking_byAnotherUser_throwsUnauthorizedActionExceptionWithoutRestoringSeats() {
        User owner = createUser(1L, "owner@example.com");
        Event event = createUpcomingEvent(10L, 12, "100.00");
        Booking booking = new Booking(owner, event, 3, new BigDecimal("100.00"), new BigDecimal("300.00"));
        booking.setId(77L);

        when(bookingRepository.findByIdWithEventAndUser(77L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(77L, "attacker@example.com"))
                .isInstanceOf(UnauthorizedActionException.class)
                .hasMessageContaining("only cancel your own");

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(event.getSeatsAvailable()).isEqualTo(12);
    }

    @Test
    void cancelBooking_afterEventStarted_throwsBusinessRuleException() {
        User owner = createUser(1L, "owner@example.com");
        Event startedEvent = new Event(
                "LIVE-1", "Live Show", "Arena", "concert",
                FIXED_NOW.minus(5, ChronoUnit.MINUTES), new BigDecimal("100.00"), 10
        );
        startedEvent.setId(15L);
        Booking booking = new Booking(owner, startedEvent, 2, new BigDecimal("100.00"), new BigDecimal("200.00"));
        booking.setId(78L);

        when(bookingRepository.findByIdWithEventAndUser(78L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(78L, "owner@example.com"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already started");

        assertThat(startedEvent.getSeatsAvailable()).isEqualTo(10);
    }

    @Test
    void cancelBooking_alreadyCancelled_throwsBusinessRuleExceptionWithoutDoubleRestoringSeats() {
        User owner = createUser(1L, "owner@example.com");
        Event event = createUpcomingEvent(10L, 15, "100.00");
        Booking booking = new Booking(owner, event, 3, new BigDecimal("100.00"), new BigDecimal("300.00"));
        booking.setId(79L);
        booking.setStatus(BookingStatus.CANCELLED);

        when(bookingRepository.findByIdWithEventAndUser(79L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(79L, "owner@example.com"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already cancelled");

        assertThat(event.getSeatsAvailable()).isEqualTo(15);
        verify(eventRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void cancelBooking_nonExistentBooking_throwsResourceNotFoundException() {
        when(bookingRepository.findByIdWithEventAndUser(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingService.cancelBooking(999L, "owner@example.com"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}