# 🎫 BookMyTicket — Production-Quality Ticket Booking System

A complete, production-grade ticket booking platform for movies and concerts with real-time seat availability, pessimistic locking, waitlist management, QR ticket generation, and email delivery.

---

## ✨ Features

| Feature | Description |
|--------|-------------|
| **Seat Locking** | Pessimistic `SELECT ... FOR UPDATE` prevents double-booking under concurrent load |
| **TTL Holds** | Seats are reserved for configurable checkout window (default 10 min), then auto-released |
| **Waitlist** | FIFO queue; freed seats auto-offered to next customer via secure token link |
| **Waitlist Offers** | OFFERED seat state distinct from HELD; 5-min acceptance window before next customer is tried |
| **QR Tickets** | ZXing-generated QR codes embedded as base64 in booking response |
| **Real-Time Updates** | Seat map polls every 4s (WebSocket-capable via STOMP/SockJS) |
| **Email Delivery** | Async JavaMail with configurable SMTP; log fallback when disabled |
| **Cancellation** | Atomic: cancel booking → release seats → trigger waitlist within one transaction |
| **Role-Based Access** | CUSTOMER / ORGANISER / ADMIN with Spring Security method-level guards |
| **API Docs** | Swagger UI at `/swagger-ui.html` |

---

## 🏗️ Architecture

```
┌─────────────────┐     REST/JSON     ┌─────────────────────────────┐
│  React Frontend │ ◄──────────────► │   Spring Boot Backend       │
│  (Vite + SPA)   │                   │                             │
│  Port 5173/3000 │  JWT Auth Header  │  Controllers → Services     │
└─────────────────┘                   │       ↓                     │
                                      │  Pessimistic Locking        │
                                      │  (SELECT FOR UPDATE)        │
                                      │       ↓                     │
                                      │  PostgreSQL 16              │
                                      │  Port 5432                  │
                                      └─────────────────────────────┘
```

### Seat State Machine

```
AVAILABLE ──hold──► HELD ──confirm──► BOOKED ──cancel──► AVAILABLE
    ▲                │                                         │
    │           expire/release                                 │
    └────────────────┘          AVAILABLE ──waitlist offer──► OFFERED
                                    ▲                             │
                                    │                    accept ─┘─► BOOKED
                                    └── expire/cancel ─────────────────┘
```

### Concurrency Model

1. **`SELECT ... FOR UPDATE`** on `EventSeat` rows guarantees exactly one transaction modifies a seat at a time
2. **Seats locked in ascending ID order** to prevent deadlocks on multi-seat holds
3. **`@Version`** on `EventSeat` provides optimistic locking backstop
4. **Schedulers re-validate state** after obtaining locks (idempotent, handles concurrent booking)
5. **WebSocket broadcasts happen after `COMMIT`** — clients never see uncommitted state

---

## 🚀 Quick Start

### Prerequisites

- Java 17+
- Node 18+
- PostgreSQL 16 (or Docker)

### 1. Database Setup

```bash
psql -U postgres -c "CREATE DATABASE ticket_booking;"
```

### 2. Backend

```bash
cd backend

# Copy and edit environment
cp ../.env.example .env

# Run (Maven wrapper downloads Maven automatically)
./mvnw.cmd spring-boot:run        # Windows
./mvnw spring-boot:run            # Mac/Linux
```

Backend starts on **http://localhost:8080**
API docs: **http://localhost:8080/swagger-ui.html**

### 3. Frontend

```bash
cd frontend
npm install
npm run dev
```

Frontend starts on **http://localhost:5173**

---

## 🐳 Docker Compose (Full Stack)

```bash
cp .env.example .env
# Edit .env with your values

docker compose up --build
```

- Frontend: http://localhost:3000
- Backend: http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui.html

---

## 🔑 Demo Accounts

After startup, the seed data creates:

| Email | Password | Role |
|-------|----------|------|
| admin@example.com | Admin@123 | ADMIN |
| organiser@example.com | Organiser@123 | ORGANISER |
| customer@example.com | Customer@123 | CUSTOMER |
| customer2@example.com | Customer@123 | CUSTOMER |

---

## 📡 API Reference

### Authentication

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auth/register` | Register new user |
| POST | `/api/auth/login` | Login, returns JWT |
| GET | `/api/auth/me` | Get current user |

### Events

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/events` | List events (paginated, filterable) |
| GET | `/api/events/{id}` | Event details with stats |
| GET | `/api/events/{id}/seats` | Seat map for event |
| POST | `/api/events` | Create event (ORGANISER) |
| PUT | `/api/events/{id}` | Update event (ORGANISER) |
| POST | `/api/events/{id}/publish` | Publish event (ORGANISER) |

### Seat Holds & Bookings

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/events/{id}/holds` | Hold seats (returns TTL) |
| DELETE | `/api/events/{id}/holds` | Release holds |
| POST | `/api/bookings` | Confirm booking from held seats |
| GET | `/api/bookings` | My bookings (paginated) |
| GET | `/api/bookings/{id}` | Booking detail + QR code |
| POST | `/api/bookings/{id}/cancel` | Cancel booking |

### Waitlist

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/events/{id}/waitlist` | Join waitlist for category |
| GET | `/api/waitlist/my-entries` | My waitlist entries + offers |
| POST | `/api/waitlist/{id}/cancel` | Cancel waitlist entry |
| POST | `/api/waitlist/offers/{token}/accept` | Accept seat offer → confirms booking |

### Admin

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET/POST | `/api/admin/venues` | Venue management |
| POST | `/api/admin/venues/{id}/seats` | Configure seat layout |
| GET | `/api/admin/users` | User management |
| PUT | `/api/admin/users/{id}/status` | Activate/deactivate user |

---

## ⚙️ Configuration

Copy `.env.example` to `.env` and configure:

```bash
# Database
DATABASE_URL=jdbc:postgresql://localhost:5432/ticket_booking
DATABASE_USERNAME=postgres
DATABASE_PASSWORD=your-password

# JWT (must be 64+ chars)
JWT_SECRET=your-very-long-secret-key

# Hold TTLs
SEAT_HOLD_MINUTES=10         # How long seats are held during checkout
WAITLIST_OFFER_MINUTES=5     # How long a waitlist offer stays open

# Email (optional)
EMAIL_ENABLED=true
EMAIL_HOST=smtp.gmail.com
EMAIL_PORT=587
EMAIL_USERNAME=your@email.com
EMAIL_PASSWORD=your-app-password
```

---

## 🧪 Testing

### Unit Tests
```bash
cd backend
./mvnw.cmd test -pl . -Dtest="BookingReferenceGeneratorTest"
```

### Integration Tests (requires Docker for Testcontainers)
```bash
cd backend
./mvnw.cmd test -pl . -Dtest="ConcurrentSeatHoldIntegrationTest"
```

The concurrency test:
- Spawns 20 threads simultaneously attempting to hold the same seat
- Asserts **exactly 1** succeeds with `SEAT_UNAVAILABLE` for the other 19
- Verifies exactly 1 `seat_holds` DB record exists after all threads complete

---

## 📁 Project Structure

```
ticket-booking-system/
├── backend/                        # Spring Boot application
│   ├── src/main/java/com/ticketbooking/
│   │   ├── controller/             # REST endpoints
│   │   │   ├── AuthController.java
│   │   │   ├── EventController.java
│   │   │   ├── BookingController.java
│   │   │   ├── WaitlistController.java
│   │   │   └── AdminController.java
│   │   ├── service/                # Business logic
│   │   │   ├── SeatHoldService.java    # Pessimistic locking
│   │   │   ├── BookingService.java     # Booking confirmation
│   │   │   ├── WaitlistService.java    # FIFO waitlist
│   │   │   ├── QrCodeService.java      # ZXing QR generation
│   │   │   └── EmailService.java       # Async SMTP
│   │   ├── scheduler/
│   │   │   ├── HoldExpirationScheduler.java      # 30s TTL cleanup
│   │   │   └── WaitlistOfferExpirationScheduler.java
│   │   ├── entity/                 # JPA entities
│   │   ├── repository/             # Spring Data JPA
│   │   ├── security/               # JWT authentication
│   │   └── config/                 # WebSocket, Security config
│   └── src/main/resources/
│       └── db/migration/           # Flyway SQL migrations
│
├── frontend/                       # React + Vite SPA
│   └── src/
│       ├── App.jsx                 # All pages + routing
│       └── index.css               # Dark mode CSS design system
│
├── database/
│   ├── migrations/V1__initial_schema.sql
│   └── seed/V99__seed_data.sql
│
├── docker-compose.yml
├── .env.example
└── README.md
```

---

## 🛡️ Security

- Passwords hashed with BCrypt (strength 10)
- JWT HS512 signed, 24-hour expiry
- All booking/waitlist endpoints require authentication
- Booking ownership validated server-side (cannot cancel others' bookings)
- Price always computed server-side from `EventSeat.price` (never trusted from client)
- Admin endpoints require `ADMIN` role
- Organiser endpoints scoped to owned events

---

## 🔒 Key Correctness Guarantees

1. **No double-booking**: `SELECT FOR UPDATE` ensures atomicity
2. **No stale holds**: Schedulers clean up every 30s; inline cleanup on next hold attempt
3. **No OFFERED/HELD confusion**: `OFFERED` is a distinct seat state, managed by separate scheduler
4. **Post-commit broadcasts**: WebSocket messages sent only after DB commit (no phantom updates)
5. **Waitlist is FIFO**: `ORDER BY created_at ASC` with `FOR UPDATE SKIP LOCKED` prevents starvation
6. **Deadlock-free**: Seats always locked in ascending ID order across all code paths
