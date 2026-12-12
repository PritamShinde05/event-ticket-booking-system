package com.incubyte.eventbooking.service;

import com.incubyte.eventbooking.dto.AddSeatsRequest;
import com.incubyte.eventbooking.dto.BookTicketsRequest;
import com.incubyte.eventbooking.dto.BookingResponse;
import com.incubyte.eventbooking.dto.EventResponse;
import com.incubyte.eventbooking.repository.BookingRepository;
import com.incubyte.eventbooking.repository.EventRepository;
import com.incubyte.eventbooking.repository.UserRepository;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;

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

    public BookingResponse bookTickets(Long eventId, BookTicketsRequest request, String userEmail) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public EventResponse addSeats(Long eventId, AddSeatsRequest request) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<BookingResponse> getUserBookings(String userEmail) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public BookingResponse cancelBooking(Long bookingId, String userEmail) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}