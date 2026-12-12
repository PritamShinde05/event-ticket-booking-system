package com.incubyte.eventbooking.controller;

import com.incubyte.eventbooking.dto.AddSeatsRequest;
import com.incubyte.eventbooking.dto.BookTicketsRequest;
import com.incubyte.eventbooking.dto.BookingResponse;
import com.incubyte.eventbooking.dto.EventResponse;
import com.incubyte.eventbooking.service.BookingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/events/{id}/book")
    public ResponseEntity<BookingResponse> bookTickets(
            @PathVariable Long id,
            @Valid @RequestBody BookTicketsRequest request,
            Authentication authentication) {
        BookingResponse booking = bookingService.bookTickets(id, request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(booking);
    }

    @PostMapping("/events/{id}/add-seats")
    public ResponseEntity<EventResponse> addSeats(
            @PathVariable Long id,
            @Valid @RequestBody AddSeatsRequest request) {
        return ResponseEntity.ok(bookingService.addSeats(id, request));
    }

    @GetMapping("/bookings/me")
    public ResponseEntity<List<BookingResponse>> getMyBookings(Authentication authentication) {
        return ResponseEntity.ok(bookingService.getUserBookings(authentication.getName()));
    }

    @PostMapping("/bookings/{id}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(bookingService.cancelBooking(id, authentication.getName()));
    }
}