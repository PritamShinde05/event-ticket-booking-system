package com.incubyte.eventbooking.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.incubyte.eventbooking.dto.AddSeatsRequest;
import com.incubyte.eventbooking.dto.BookTicketsRequest;
import com.incubyte.eventbooking.dto.CreateEventRequest;
import com.incubyte.eventbooking.dto.LoginRequest;
import com.incubyte.eventbooking.dto.RegisterRequest;
import com.incubyte.eventbooking.dto.UpdateEventRequest;
import com.incubyte.eventbooking.entity.Event;
import com.incubyte.eventbooking.entity.Role;
import com.incubyte.eventbooking.entity.User;
import com.incubyte.eventbooking.repository.BookingRepository;
import com.incubyte.eventbooking.repository.EventRepository;
import com.incubyte.eventbooking.repository.UserRepository;
import com.incubyte.eventbooking.service.BookingService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class EventBookingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private BookingService bookingService;

    @BeforeEach
    void cleanDatabase() {
        bookingRepository.deleteAll();
        eventRepository.deleteAll();
        userRepository.deleteAll();
    }

    private String registerAndGetToken(String name, String email, String password) throws Exception {
        RegisterRequest req = new RegisterRequest(name, email, password);
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private String createAdminAndGetToken() throws Exception {
        User admin = new User("Admin User", "admin@test.com", passwordEncoder.encode("Admin@123"), Role.ADMIN);
        userRepository.save(admin);

        LoginRequest login = new LoginRequest("admin@test.com", "Admin@123");
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void security_regularUserCannotCreateUpdateDeleteEventsOrAddSeats() throws Exception {
        String userToken = registerAndGetToken("Normal User", "user@test.com", "pass1234");
        CreateEventRequest createReq = new CreateEventRequest(
                "SEC-01", "Restricted Event", "Hall A", "concert",
                Instant.now().plus(3, ChronoUnit.DAYS), new BigDecimal("99.00"), 50
        );

        mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/events/1")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/events/1")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/events/1/add-seats")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AddSeatsRequest(10))))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUser_cannotAccessProtectedBookingEndpoints() throws Exception {
        mockMvc.perform(get("/api/bookings/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/events/1/book")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new BookTicketsRequest(1))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void fullEndToEndLifecycle_adminCreatesEvent_userBooksAndCancels_seatsRestored() throws Exception {
        String adminToken = createAdminAndGetToken();
        String aliceToken = registerAndGetToken("Alice", "alice@test.com", "pass1234");
        String bobToken = registerAndGetToken("Bob", "bob@test.com", "pass1234");

        // 1. Admin creates event with 10 seats
        CreateEventRequest createReq = new CreateEventRequest(
                "ROCK-2026", "Rock Festival", "Mumbai Arena", "concert",
                Instant.now().plus(5, ChronoUnit.DAYS), new BigDecimal("250.00"), 10
        );
        MvcResult createResult = mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventCode").value("ROCK-2026"))
                .andExpect(jsonPath("$.seatsAvailable").value(10))
                .andReturn();

        long eventId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        // 2. Duplicate event code is rejected with 409 Conflict
        mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isConflict());

        // 3. Search endpoint finds the event by venue and price range
        mockMvc.perform(get("/api/events/search")
                        .param("venue", "Mumbai")
                        .param("minPrice", "200")
                        .param("maxPrice", "300"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].eventCode").value("ROCK-2026"));

        // 4. Alice books 3 tickets -> seats drop to 7, total = 750.00
        MvcResult bookResult = mockMvc.perform(post("/api/events/" + eventId + "/book")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new BookTicketsRequest(3))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tickets").value(3))
                .andExpect(jsonPath("$.totalPrice").value(750.00))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andReturn();

        long bookingId = objectMapper.readTree(bookResult.getResponse().getContentAsString()).get("id").asLong();

        Event afterBooking = eventRepository.findById(eventId).orElseThrow();
        assertThat(afterBooking.getSeatsAvailable()).isEqualTo(7);

        // 5. Bob cannot cancel Alice's booking -> 403 Forbidden
        mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden());

        // 6. Alice views her bookings
        mockMvc.perform(get("/api/bookings/me")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(bookingId));

        // 7. Alice cancels her booking -> seats restored back to 10
        mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        Event afterCancel = eventRepository.findById(eventId).orElseThrow();
        assertThat(afterCancel.getSeatsAvailable()).isEqualTo(10);

        // 8. Cancelling the same booking twice -> 400 Bad Request, seats remain 10
        mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isBadRequest());

        Event afterSecondCancel = eventRepository.findById(eventId).orElseThrow();
        assertThat(afterSecondCancel.getSeatsAvailable()).isEqualTo(10);

        // 9. Admin adds 25 seats -> seats become 35
        mockMvc.perform(post("/api/events/" + eventId + "/add-seats")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AddSeatsRequest(25))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seatsAvailable").value(35));

        // 10. Admin updates event details
        UpdateEventRequest updateReq = new UpdateEventRequest(
                "ROCK-2026", "Rock Festival Grand Finale", "Mumbai Arena", "concert",
                Instant.now().plus(6, ChronoUnit.DAYS), new BigDecimal("275.00"), 35
        );
        mockMvc.perform(put("/api/events/" + eventId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Rock Festival Grand Finale"));
    }

    @Test
    void concurrentBookings_preventOversellingWhenMultipleUsersRaceForLimitedSeats() throws Exception {
        Event limitedEvent = new Event(
                "RACE-01", "Exclusive Workshop", "Tech Hub", "conference",
                Instant.now().plus(4, ChronoUnit.DAYS), new BigDecimal("100.00"), 5
        );
        limitedEvent = eventRepository.save(limitedEvent);
        final Long eventId = limitedEvent.getId();

        int threadCount = 10;
        List<String> emails = new ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            String email = "racer" + i + "@test.com";
            userRepository.save(new User("Racer " + i, email, "hashed", Role.USER));
            emails.add(email);
        }

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch startGun = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Callable<Void>> tasks = new ArrayList<>();
        for (String email : emails) {
            tasks.add(() -> {
                readyLatch.countDown();
                startGun.await();
                try {
                    bookingService.bookTickets(eventId, new BookTicketsRequest(1), email);
                    successCount.incrementAndGet();
                } catch (Exception ex) {
                    failureCount.incrementAndGet();
                }
                return null;
            });
        }

        List<Future<Void>> futures = new ArrayList<>();
        for (Callable<Void> task : tasks) {
            futures.add(executor.submit(task));
        }

        readyLatch.await();
        startGun.countDown();

        for (Future<Void> future : futures) {
            future.get();
        }
        executor.shutdown();

        Event finalEvent = eventRepository.findById(eventId).orElseThrow();
        assertThat(successCount.get()).isEqualTo(5);
        assertThat(failureCount.get()).isEqualTo(5);
        assertThat(finalEvent.getSeatsAvailable()).isZero();
        assertThat(bookingRepository.count()).isEqualTo(5L);
    }
}