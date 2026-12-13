# AI Prompts & Workflow Log

This document records the structured prompts, architectural decisions, and human verification steps used while building the **Event Ticket Booking System (`TicketPulse`)**.

---

## 1. Architecture & Database Schema Planning
* **Prompt Summary:** Analyze the Event Ticket Booking System specification, break down all functional and non-functional requirements (`REQ-01` through `REQ-12`, `PROC-01` through `PROC-05`), and design a normalized MySQL InnoDB schema (`users`, `events`, `bookings`) with Spring Boot 3.4 + React + Tailwind CSS.
* **AI Output:** Proposed 3NF relational tables with unique constraints (`users.email`, `events.event_code`), `BigDecimal` monetary columns (`unit_price_at_booking`, `total_price`), `Clock` injection for deterministic time testing, and pessimistic row locking (`SELECT ... FOR UPDATE`) to prevent ticket overselling.
* **Human Verification:** Verified schema auto-generation in MySQL 8.0 (`event_booking_db`) and confirmed `EventBookingApplicationTests` booted cleanly against MySQL.

---

## 2. TDD Cycle 1 — Authentication & Role-Based Security (`AuthService`)
* **Prompt Summary:** Write failing JUnit 5 + Mockito unit tests (`RED`) for user registration (BCrypt password hashing, duplicate email rejection, default `USER` role) and login (JWT generation, invalid email/password rejection), then implement `AuthService`, `JwtService`, `SecurityConfig`, and `AuthController` (`GREEN`).
* **AI Output:** Generated 5 unit tests in `AuthServiceTest` and stateless JWT filter + RBAC rules in `SecurityConfig`.
* **Human Verification:** Executed `mvn test -Dtest=AuthServiceTest` to confirm 5 RED failures before implementation (`test(red):` commit), then implemented production code and confirmed all 6 tests passed (`feat(green):` commit).

---

## 3. TDD Cycle 2 — Event Management & Multi-Criteria Search (`EventService`)
* **Prompt Summary:** Write failing unit tests (`RED`) for event creation with unique `eventCode`, update with self-code preservation vs. cross-event duplicate rejection, deletion blocking when bookings exist, upcoming event filtering (`eventDateTime > now`), and JPQL multi-criteria search (`name`, `venue`, `category`, date range, price range), then implement `EventService` and `EventController` (`GREEN`).
* **AI Output:** Generated 9 unit tests in `EventServiceTest` and query-normalized service/controller methods.
* **Human Verification:** Confirmed 9 RED failures first, committed `test(red):`, implemented service/controller, and verified 15/15 passing tests (`feat(green):`).

---

## 4. TDD Cycle 3 — Transactional Booking, Seat Addition & Cancellation (`BookingService`)
* **Prompt Summary:** Write failing unit tests (`RED`) for ticket booking (seat deduction, `totalPrice` calculation, unit price snapshotting, sold-out/past-event/invalid-count rejection), admin seat addition, user booking history, and booking cancellation (owner-only enforcement, pre-event cutoff, seat restoration, duplicate cancellation prevention), then implement `BookingService` and `BookingController` (`GREEN`).
* **AI Output:** Generated 13 unit tests in `BookingServiceTest` and transactional pessimistic-locking implementation in `BookingService`.
* **Human Verification:** Verified 13 RED failures first, committed `test(red):`, implemented `BookingService` and `BookingController`, and verified 28/28 passing tests (`feat(green):`).

---

## 5. Integration, RBAC & Multi-Threaded Concurrency Verification
* **Prompt Summary:** Create an idempotent `AdminDataSeeder` and full-stack `@SpringBootTest` + `MockMvc` integration tests verifying HTTP `401`/`403`/`409`/`400` responses and a 10-thread `CountDownLatch` concurrent booking race on a 5-seat event against MySQL InnoDB.
* **AI Output:** Generated `EventBookingIntegrationTest` with 4 end-to-end tests including multi-threaded concurrency validation.
* **Human Verification:** Executed `mvn test` against local MySQL 8.0 and confirmed 32/32 tests passing with exactly 5 bookings succeeding, 5 failing cleanly, and 0 remaining seats (zero overselling).

---

## 6. React + Tailwind CSS Single-Page Application
* **Prompt Summary:** Build a responsive React SPA using Tailwind CSS with `AuthContext`, centralized `apiClient`, upcoming events dashboard with multi-criteria search/filters, ticket booking cards (disabling sold-out or started events), My Bookings cancellation view, and an Admin Panel for event CRUD and seat inventory management.
* **AI Output:** Generated modular React components (`Navbar`, `AuthModal`, `EventCard`, `EventsDashboard`, `MyBookingsPage`, `AdminPanel`) and centralized `fetch` wrapper.
* **Human Verification:** Resolved missing module import path during `npm run build`, compiled production bundle cleanly, ran backend + frontend locally, and manually tested Admin and User flows in the browser.