# TicketPulse — Event Ticket Booking System

A full-stack **Event Ticket Booking System** built with **Java 21, Spring Boot 3.4, MySQL 8.0, React, and Tailwind CSS**, developed using strict **Test-Driven Development (TDD)** and concurrency-safe transactional seat management.

---

## Features

### Public & Authenticated Users

- **JWT Authentication & Registration:** Secure registration (`POST /api/auth/register`) and login (`POST /api/auth/login`) with BCrypt password hashing and stateless Bearer tokens.
- **Upcoming Events Dashboard:** Displays all future events (`eventDateTime > now`) with real-time seat availability, pricing, venue, and category badges.
- **Multi-Criteria Event Search & Filtering:** Filter events dynamically by **name**, **venue**, **category**, **date/time range**, and **price range** (`GET /api/events/search`).
- **Concurrency-Safe Ticket Booking:** Book one or more tickets (`POST /api/events/{id}/book`) backed by MySQL InnoDB pessimistic row locking (`SELECT ... FOR UPDATE`) to prevent overselling under concurrent traffic. Automatically disables booking for sold-out or already-started events.
- **My Bookings & Self-Service Cancellation:** View booking history (`GET /api/bookings/me`) with price-at-booking snapshots and cancel confirmed bookings (`POST /api/bookings/{id}/cancel`) before event start time to automatically release seats back to inventory.

### Admin Capabilities (`ROLE_ADMIN`)

- **Event Management (CRUD):** Create events with unique `eventCode` enforcement (`POST /api/events`), update event details (`PUT /api/events/{id}`), and delete unbooked events (`DELETE /api/events/{id}`).
- **Seat Inventory Top-Up:** Add additional seats to existing events (`POST /api/events/{id}/add-seats`).

---

## Tech Stack

| Layer | Technology |
|---|---|
| **Backend** | Java 21, Spring Boot 3.4.3, Spring Web, Spring Security (JWT), Spring Data JPA, Bean Validation |
| **Database** | MySQL 8.0 (InnoDB, pessimistic locking via `@Lock(LockModeType.PESSIMISTIC_WRITE)`) |
| **Frontend** | React 19, Vite, Tailwind CSS, HTML5, CSS3, Fetch API |
| **Testing** | JUnit 5, Mockito, AssertJ, Spring Boot Test (`MockMvc`), Multi-threaded Concurrency Harness |

---

## Project Structure

```text
event-ticket-booking-system/
├── backend/                  # Spring Boot REST API & JUnit 5 TDD test suite
│   ├── src/main/java/com/incubyte/eventbooking/
│   │   ├── config/           # SecurityConfig, ClockConfig, AdminDataSeeder
│   │   ├── controller/       # AuthController, EventController, BookingController
│   │   ├── dto/              # Request/Response Java records with validation
│   │   ├── entity/           # User, Event, Booking, Role, BookingStatus
│   │   ├── exception/        # GlobalExceptionHandler & custom domain exceptions
│   │   ├── repository/       # Spring Data JPA repositories + JPQL search + row locks
│   │   ├── security/         # JwtService, JwtAuthenticationFilter, CustomUserDetailsService
│   │   └── service/          # AuthService, EventService, BookingService
│   └── src/test/java/com/incubyte/eventbooking/
│       ├── integration/      # End-to-end HTTP, RBAC & 10-thread concurrency tests
│       └── service/          # Isolated TDD unit tests (Auth, Event, Booking)
├── frontend/                 # React + Tailwind CSS Single-Page Application
│   └── src/
│       ├── api/              # Centralized HTTP client with automatic JWT header injection
│       ├── components/       # Navbar, AuthModal, EventCard, EventsDashboard, MyBookingsPage, AdminPanel
│       └── context/          # AuthContext (session & role management)
├── prompts/                  # Structured log of AI prompts and verification steps
├── screenshots/              # End-to-end UI verification screenshots
└── README.md                 # Project documentation
```

---

## Local Setup & Running Instructions

### Prerequisites

Make sure the following software is installed:

- JDK 21+
- Maven 3.9+
- MySQL 8.0+ running locally on `localhost:3306`
- Node.js 20+
- npm

### 1. Configure MySQL Database

Start your MySQL server and create the database:

```sql
CREATE DATABASE IF NOT EXISTS event_booking_db;
```

Update the database credentials in:

```text
backend/src/main/resources/application-local.properties
```

If your MySQL username or password differs from `root` / `root`, update the corresponding configuration values.

### 2. Run the Backend

Open a terminal and execute:

```bash
cd backend
mvn spring-boot:run
```

The Spring Boot backend will start at:

```text
http://localhost:8080
```

On first startup, `AdminDataSeeder` automatically provisions a default Admin account:

| Field | Value |
|---|---|
| Admin Email | `admin@eventbooking.com` |
| Admin Password | `Admin@123` |

### 3. Run the Frontend

Open another terminal and execute:

```bash
cd frontend
npm install
npm run dev
```

The React frontend will start at:

```text
http://localhost:5173
```

Open [http://localhost:5173](http://localhost:5173) in your browser to access TicketPulse.

---

## REST API Reference

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register a new USER account and return JWT |
| POST | `/api/auth/login` | Public | Authenticate user/admin and return JWT |
| GET | `/api/events` | Public | List upcoming events (`eventDateTime > now`) |
| GET | `/api/events/search` | Public | Filter by name, venue, category, startDate, endDate, minPrice, maxPrice |
| POST | `/api/events` | ADMIN | Create a new event (enforces unique eventCode) |
| PUT | `/api/events/{id}` | ADMIN | Update an existing event |
| DELETE | `/api/events/{id}` | ADMIN | Delete an event (blocked if bookings exist) |
| POST | `/api/events/{id}/add-seats` | ADMIN | Add additional seats to an event |
| POST | `/api/events/{id}/book` | Authenticated | Book 1..N tickets (pessimistically locked) |
| GET | `/api/bookings/me` | Authenticated | Retrieve current user's bookings |
| POST | `/api/bookings/{id}/cancel` | Owner | Cancel booking before event start and restore seats |

**Authentication:** Protected endpoints require a valid JWT Bearer token in the HTTP Authorization header.

```http
Authorization: Bearer <your-jwt-token>
```

---

## Automated Test Report

The backend test suite is developed using strict Test-Driven Development (TDD).

### Running the Tests

Execute the following commands:

```bash
cd backend
mvn test
```

### Test Suite Results

| Test Suite | Tests | Coverage Focus |
|---|---:|---|
| `AuthServiceTest` | 5 | Registration, BCrypt hashing, duplicate email (409), login, bad credentials (401) |
| `EventServiceTest` | 9 | Unique eventCode create/update, deletion protection, upcoming filter, search normalization |
| `BookingServiceTest` | 13 | Multi-ticket total calculation, seat deduction, sold-out/past checks, owner-only cancel, seat restoration |
| `EventBookingIntegrationTest` | 4 | MockMvc HTTP RBAC (401/403), full MySQL lifecycle, 10-thread concurrent booking stress test |
| `EventBookingApplicationTests` | 1 | Full Spring Boot + Hibernate + MySQL context boot verification |
| **Total** | **32** | **100% Pass Rate (BUILD SUCCESS)** |

### Test Coverage Highlights

- **Authentication:** Registration, password hashing, duplicate email validation, successful login, and invalid credentials.
- **Event Management:** Event creation, updating, unique event codes, deletion restrictions, upcoming-event filtering, and search.
- **Booking Management:** Multi-ticket booking, price calculations, inventory deduction, sold-out event validation, cancellation, and seat restoration.
- **Role-Based Access Control (RBAC):** Authentication and authorization verification using HTTP integration tests.
- **Concurrency Testing:** Multi-threaded booking verification using MySQL InnoDB pessimistic locking.

### Concurrency Verification

A multi-threaded concurrency test uses `CountDownLatch` to simulate 10 concurrent booking requests against an event with only 5 available seats.

**Expected verification result:**

- 10 concurrent booking requests.
- 5 available seats.
- Exactly 5 confirmed bookings.
- 5 rejected booking attempts.
- 0 oversold seats.

This verifies that transactional pessimistic row locking protects seat inventory under concurrent booking requests.

---

## Screenshots

Application screenshots captured during local end-to-end verification are stored in the `screenshots/` directory.

### 1. Upcoming Events Dashboard & Multi-Criteria Search

![Upcoming Events Dashboard](screenshots/upcoming-events-dashboard.png)

### 2. Ticket Booking & Seat Availability Decrement

![Ticket Booking](screenshots/ticket-booking.png)

### 3. My Bookings & Booking Cancellation

![My Bookings](screenshots/my-bookings.png)

### 4. Admin Panel (Event Creation, Update & Seat Inventory Management)

![Admin Panel](screenshots/admin-panel.png)

---

## My AI Usage

### Tools Used

**Gemini / Antigravity IDE / GitHub Copilot**

AI tools were used as collaborative pair-programming assistants throughout the development process for requirement decomposition, designing strict RED-first unit tests, structuring Spring Security JWT configuration, and scaffolding Tailwind CSS components.

### How AI Was Used & Verified

#### 1. Test-Driven Development (RED → GREEN)

Every core backend service (`AuthService`, `EventService`, and `BookingService`) was developed by first writing failing unit tests before implementing the corresponding functionality.

The development workflow followed:

- **RED:** Write tests that initially fail because the required functionality is not implemented.
- **GREEN:** Implement the minimum required functionality to make the tests pass.
- **REFACTOR:** Improve the implementation while keeping the tests passing.

Git commits were organized to distinguish test-first changes (`test(red):`) from implementation changes (`feat(green):`).

#### 2. Manual Verification & Debugging

AI-assisted development was followed by manual debugging, execution, and verification.

The following activities were performed:

- Verified Java 27 + ByteBuddy Mockito compatibility in `pom.xml`.
- Wrote and executed a multi-threaded `CountDownLatch` integration test against live MySQL 8.0 InnoDB.
- Verified that 10 concurrent booking requests for 5 available seats result in exactly 5 confirmed bookings and 0 oversold seats.
- Fixed a frontend module resolution issue encountered during `npm run build`.
- Manually verified Admin and User workflows end-to-end in the browser.

#### 3. Human Verification & Responsibility

AI-generated suggestions and code were reviewed, executed, debugged, and tested during development.

Final implementation decisions and verification were based on actual application execution, automated test results, and manual end-to-end testing.

#### 4. Detailed Prompt Log

See [`prompts/ai-prompts-log.md`](prompts/ai-prompts-log.md) for the chronological record of prompts, architectural decisions, and verification steps.
---

## Development Approach

TicketPulse was developed with an emphasis on:

- Clean layered architecture.
- RESTful API design.
- Secure authentication and authorization.
- Transactional database operations.
- Concurrency-safe seat inventory management.
- Test-Driven Development.
- Responsive frontend development.
- Automated testing and manual verification.

---

## License

This project is developed for educational and portfolio purposes.