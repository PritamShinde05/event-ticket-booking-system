package com.incubyte.eventbooking.service;

import com.incubyte.eventbooking.dto.AddSeatsRequest;
import com.incubyte.eventbooking.dto.BookTicketsRequest;
import com.incubyte.eventbooking.dto.BookingResponse;
import com.incubyte.eventbooking.dto.EventResponse;
import com.incubyte.eventbooking.entity.Booking;
import com.incubyte.eventbooking.entity.BookingStatus;
import com.incubyte.eventbooking.entity.Event;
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
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    public BookingService(
            BookingRepository bookingRepository,
            EventRepository eventRepository,
            UserRepository userRepository,
            Clock clock) {
        this.bookingRepository = bookingRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Transactional
    public BookingResponse bookTickets(Long eventId, BookTicketsRequest request, String userEmail) {
        User user = userRepository.findByEmailIgnoreCase(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userEmail));

        Event event = eventRepository.findByIdForUpdate(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));

        Instant now = Instant.now(clock);
        if (!event.getEventDateTime().isAfter(now)) {
            throw new BusinessRuleException("Cannot book tickets for an event that has already started or passed.");
        }

        int requestedTickets = request.tickets() != null ? request.tickets() : 0;
        if (requestedTickets < 1) {
            throw new BusinessRuleException("Number of tickets must be at least 1.");
        }

        if (event.getSeatsAvailable() <= 0) {
            throw new BusinessRuleException("This event is sold out.");
        }

        if (requestedTickets > event.getSeatsAvailable()) {
            throw new BusinessRuleException(
                    "Requested tickets (" + requestedTickets + ") exceed seats available (" + event.getSeatsAvailable() + ")."
            );
        }

        event.setSeatsAvailable(event.getSeatsAvailable() - requestedTickets);
        eventRepository.save(event);

        BigDecimal unitPrice = event.getTicketPrice();
        BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(requestedTickets));

        Booking booking = new Booking(user, event, requestedTickets, unitPrice, totalPrice);
        Booking savedBooking = bookingRepository.save(booking);

        return BookingResponse.fromEntity(savedBooking);
    }

    @Transactional
    public EventResponse addSeats(Long eventId, AddSeatsRequest request) {
        Event event = eventRepository.findByIdForUpdate(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));

        int seatsToAdd = request.seats() != null ? request.seats() : 0;
        if (seatsToAdd < 1) {
            throw new BusinessRuleException("Number of seats to add must be at least 1.");
        }

        event.setSeatsAvailable(event.getSeatsAvailable() + seatsToAdd);
        Event updated = eventRepository.save(event);

        return EventResponse.fromEntity(updated);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getUserBookings(String userEmail) {
        User user = userRepository.findByEmailIgnoreCase(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userEmail));

        return bookingRepository.findByUserIdWithEventAndUser(user.getId())
                .stream()
                .map(BookingResponse::fromEntity)
                .toList();
    }

    @Transactional
    public BookingResponse cancelBooking(Long bookingId, String userEmail) {
        Booking booking = bookingRepository.findByIdWithEventAndUser(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        if (!booking.getUser().getEmail().equalsIgnoreCase(userEmail)) {
            throw new UnauthorizedActionException("You can only cancel your own bookings.");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BusinessRuleException("This booking is already cancelled.");
        }

        Instant now = Instant.now(clock);
        if (!booking.getEvent().getEventDateTime().isAfter(now)) {
            throw new BusinessRuleException("Cannot cancel a booking after the event has already started.");
        }

        Event lockedEvent = eventRepository.findByIdForUpdate(booking.getEvent().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + booking.getEvent().getId()));

        lockedEvent.setSeatsAvailable(lockedEvent.getSeatsAvailable() + booking.getTickets());
        eventRepository.save(lockedEvent);

        booking.setStatus(BookingStatus.CANCELLED);
        Booking saved = bookingRepository.save(booking);

        return BookingResponse.fromEntity(saved);
    }
}