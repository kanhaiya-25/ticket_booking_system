-- Ticket Booking System - Initial Schema
-- PostgreSQL

-- Users table
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20),
    role VARCHAR(20) NOT NULL CHECK (role IN ('CUSTOMER', 'ORGANISER', 'ADMIN')),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Venues table
CREATE TABLE venues (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    address VARCHAR(500),
    city VARCHAR(100),
    total_capacity INTEGER DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Seat categories (per venue)
CREATE TABLE seat_categories (
    id BIGSERIAL PRIMARY KEY,
    venue_id BIGINT NOT NULL REFERENCES venues(id) ON DELETE CASCADE,
    name VARCHAR(50) NOT NULL,
    color_code VARCHAR(7),
    sort_order INTEGER DEFAULT 0
);

-- Permanent venue seats
CREATE TABLE seats (
    id BIGSERIAL PRIMARY KEY,
    venue_id BIGINT NOT NULL REFERENCES venues(id) ON DELETE CASCADE,
    category_id BIGINT NOT NULL REFERENCES seat_categories(id),
    row_label VARCHAR(5) NOT NULL,
    col_number INTEGER NOT NULL,
    label VARCHAR(10) NOT NULL,
    position_x INTEGER DEFAULT 0,
    position_y INTEGER DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE(venue_id, row_label, col_number)
);

-- Events
CREATE TABLE events (
    id BIGSERIAL PRIMARY KEY,
    organiser_id BIGINT NOT NULL REFERENCES users(id),
    venue_id BIGINT NOT NULL REFERENCES venues(id),
    title VARCHAR(255) NOT NULL,
    description TEXT,
    event_type VARCHAR(20) NOT NULL CHECK (event_type IN ('MOVIE', 'CONCERT', 'OTHER')),
    poster_url VARCHAR(500),
    event_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'CANCELLED', 'COMPLETED')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_event_organiser ON events(organiser_id);
CREATE INDEX idx_event_venue ON events(venue_id);
CREATE INDEX idx_event_date ON events(event_date);
CREATE INDEX idx_event_status ON events(status);

-- Event-specific seat inventory (separate from venue seats)
CREATE TABLE event_seats (
    id BIGSERIAL PRIMARY KEY,
    event_id BIGINT NOT NULL REFERENCES events(id) ON DELETE CASCADE,
    seat_id BIGINT NOT NULL REFERENCES seats(id),
    category_id BIGINT NOT NULL REFERENCES seat_categories(id),
    price DECIMAL(10, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' CHECK (status IN ('AVAILABLE', 'HELD', 'BOOKED', 'OFFERED', 'BLOCKED')),
    version INTEGER NOT NULL DEFAULT 0,
    UNIQUE(event_id, seat_id)
);

CREATE INDEX idx_event_seat_event_status ON event_seats(event_id, status);
CREATE INDEX idx_event_seat_event ON event_seats(event_id);

-- Seat holds (temporary reservations with TTL)
CREATE TABLE seat_holds (
    id BIGSERIAL PRIMARY KEY,
    event_seat_id BIGINT NOT NULL UNIQUE REFERENCES event_seats(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id),
    held_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_seat_hold_expires ON seat_holds(expires_at);
CREATE INDEX idx_seat_hold_user ON seat_holds(user_id);

-- Bookings
CREATE TABLE bookings (
    id BIGSERIAL PRIMARY KEY,
    reference VARCHAR(20) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL REFERENCES users(id),
    event_id BIGINT NOT NULL REFERENCES events(id),
    total_amount DECIMAL(10, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED' CHECK (status IN ('CONFIRMED', 'CANCELLED')),
    qr_code_data TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cancelled_at TIMESTAMP
);

CREATE INDEX idx_booking_user ON bookings(user_id);
CREATE INDEX idx_booking_event ON bookings(event_id);
CREATE INDEX idx_booking_reference ON bookings(reference);

-- Booking seats (which seats are part of which booking)
CREATE TABLE booking_seats (
    id BIGSERIAL PRIMARY KEY,
    booking_id BIGINT NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    event_seat_id BIGINT NOT NULL REFERENCES event_seats(id),
    price_paid DECIMAL(10, 2) NOT NULL
);

-- Waitlist entries
CREATE TABLE waitlist_entries (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    event_id BIGINT NOT NULL REFERENCES events(id),
    category_id BIGINT NOT NULL REFERENCES seat_categories(id),
    status VARCHAR(20) NOT NULL DEFAULT 'WAITING' CHECK (status IN ('WAITING', 'OFFERED', 'FULFILLED', 'EXPIRED', 'CANCELLED')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_waitlist_event_category_status ON waitlist_entries(event_id, category_id, status, created_at);
CREATE INDEX idx_waitlist_user ON waitlist_entries(user_id);

-- Partial unique index: prevent duplicate active waitlist entries per user/event/category
CREATE UNIQUE INDEX idx_waitlist_unique_active ON waitlist_entries(user_id, event_id, category_id) WHERE status = 'WAITING';

-- Waitlist offers
CREATE TABLE waitlist_offers (
    id BIGSERIAL PRIMARY KEY,
    waitlist_entry_id BIGINT NOT NULL REFERENCES waitlist_entries(id),
    event_seat_id BIGINT NOT NULL REFERENCES event_seats(id),
    token VARCHAR(255) NOT NULL UNIQUE,
    offered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'ACCEPTED', 'EXPIRED'))
);

CREATE INDEX idx_waitlist_offer_token ON waitlist_offers(token);
CREATE INDEX idx_waitlist_offer_expires_status ON waitlist_offers(expires_at, status);

-- Email logs
CREATE TABLE email_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id),
    recipient_email VARCHAR(255) NOT NULL,
    subject VARCHAR(500) NOT NULL,
    email_type VARCHAR(50) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    error_message TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sent_at TIMESTAMP
);
