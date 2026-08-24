-- Ticket Booking System - Seed Data
-- DEVELOPMENT ONLY - Do not use these credentials in production!

-- ============================================================
-- USERS (password is BCrypt hash of the password shown in comments)
-- ============================================================

-- Admin: admin@example.com / Admin@123
INSERT INTO users (email, password_hash, first_name, last_name, phone, role, active)
VALUES ('admin@example.com', '$2a$10$7XlVrqBRohrn0rEqp8iJoOyfYlc8jcPUYH0p4/0KpFnhWLTGbvpOW', 'System', 'Admin', '+1234567890', 'ADMIN', true);

-- Organiser: organiser@example.com / Organiser@123
INSERT INTO users (email, password_hash, first_name, last_name, phone, role, active)
VALUES ('organiser@example.com', '$2a$10$.Tk.A/oTo1/K9UtU6U17/enRLYTFXTRzgqL8Q0LcdkA8fCVkiO2PG', 'Event', 'Organiser', '+1234567891', 'ORGANISER', true);

-- Customer: customer@example.com / Customer@123
INSERT INTO users (email, password_hash, first_name, last_name, phone, role, active)
VALUES ('customer@example.com', '$2a$10$BNBg6PGIeEliMEhOdECmZ.sWdXVJio0rZu3svzWUq2vWVeReWvhEi', 'John', 'Customer', '+1234567892', 'CUSTOMER', true);

-- Additional customer for testing: customer2@example.com / Customer@123
INSERT INTO users (email, password_hash, first_name, last_name, phone, role, active)
VALUES ('customer2@example.com', '$2a$10$BNBg6PGIeEliMEhOdECmZ.sWdXVJio0rZu3svzWUq2vWVeReWvhEi', 'Jane', 'Doe', '+1234567893', 'CUSTOMER', true);

-- ============================================================
-- VENUES
-- ============================================================

-- Venue 1: Cinema Hall
INSERT INTO venues (id, name, address, city, total_capacity, active)
VALUES (1, 'Grand Cinema Hall', '123 Movie Street', 'Mumbai', 36, true);

-- Venue 2: Concert Arena
INSERT INTO venues (id, name, address, city, total_capacity, active)
VALUES (2, 'Skyline Concert Arena', '456 Music Avenue', 'Bangalore', 48, true);

-- ============================================================
-- SEAT CATEGORIES
-- ============================================================

-- Cinema categories
INSERT INTO seat_categories (id, venue_id, name, color_code, sort_order) VALUES (1, 1, 'VIP', '#FFD700', 1);
INSERT INTO seat_categories (id, venue_id, name, color_code, sort_order) VALUES (2, 1, 'PREMIUM', '#C0C0C0', 2);
INSERT INTO seat_categories (id, venue_id, name, color_code, sort_order) VALUES (3, 1, 'STANDARD', '#CD7F32', 3);

-- Concert categories
INSERT INTO seat_categories (id, venue_id, name, color_code, sort_order) VALUES (4, 2, 'VIP', '#FFD700', 1);
INSERT INTO seat_categories (id, venue_id, name, color_code, sort_order) VALUES (5, 2, 'PREMIUM', '#C0C0C0', 2);
INSERT INTO seat_categories (id, venue_id, name, color_code, sort_order) VALUES (6, 2, 'STANDARD', '#CD7F32', 3);

-- ============================================================
-- SEATS - Cinema Hall (6 rows x 6 cols = 36 seats)
-- ============================================================
-- Row A - VIP (front row)
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 1, 'A', 1, 'A1', 0, 0, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 1, 'A', 2, 'A2', 1, 0, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 1, 'A', 3, 'A3', 2, 0, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 1, 'A', 4, 'A4', 3, 0, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 1, 'A', 5, 'A5', 4, 0, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 1, 'A', 6, 'A6', 5, 0, true);

-- Row B - VIP
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 1, 'B', 1, 'B1', 0, 1, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 1, 'B', 2, 'B2', 1, 1, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 1, 'B', 3, 'B3', 2, 1, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 1, 'B', 4, 'B4', 3, 1, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 1, 'B', 5, 'B5', 4, 1, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 1, 'B', 6, 'B6', 5, 1, true);

-- Row C - Premium
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 2, 'C', 1, 'C1', 0, 2, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 2, 'C', 2, 'C2', 1, 2, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 2, 'C', 3, 'C3', 2, 2, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 2, 'C', 4, 'C4', 3, 2, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 2, 'C', 5, 'C5', 4, 2, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 2, 'C', 6, 'C6', 5, 2, true);

-- Row D - Premium
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 2, 'D', 1, 'D1', 0, 3, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 2, 'D', 2, 'D2', 1, 3, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 2, 'D', 3, 'D3', 2, 3, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 2, 'D', 4, 'D4', 3, 3, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 2, 'D', 5, 'D5', 4, 3, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 2, 'D', 6, 'D6', 5, 3, true);

-- Row E - Standard
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 3, 'E', 1, 'E1', 0, 4, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 3, 'E', 2, 'E2', 1, 4, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 3, 'E', 3, 'E3', 2, 4, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 3, 'E', 4, 'E4', 3, 4, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 3, 'E', 5, 'E5', 4, 4, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 3, 'E', 6, 'E6', 5, 4, true);

-- Row F - Standard
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 3, 'F', 1, 'F1', 0, 5, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 3, 'F', 2, 'F2', 1, 5, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 3, 'F', 3, 'F3', 2, 5, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 3, 'F', 4, 'F4', 3, 5, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 3, 'F', 5, 'F5', 4, 5, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (1, 3, 'F', 6, 'F6', 5, 5, true);

-- ============================================================
-- SEATS - Concert Arena (8 rows x 6 cols = 48 seats)
-- ============================================================
-- Rows A-B: VIP
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 4, 'A', 1, 'A1', 0, 0, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 4, 'A', 2, 'A2', 1, 0, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 4, 'A', 3, 'A3', 2, 0, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 4, 'A', 4, 'A4', 3, 0, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 4, 'A', 5, 'A5', 4, 0, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 4, 'A', 6, 'A6', 5, 0, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 4, 'B', 1, 'B1', 0, 1, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 4, 'B', 2, 'B2', 1, 1, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 4, 'B', 3, 'B3', 2, 1, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 4, 'B', 4, 'B4', 3, 1, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 4, 'B', 5, 'B5', 4, 1, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 4, 'B', 6, 'B6', 5, 1, true);
-- Rows C-D: Premium
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 5, 'C', 1, 'C1', 0, 2, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 5, 'C', 2, 'C2', 1, 2, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 5, 'C', 3, 'C3', 2, 2, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 5, 'C', 4, 'C4', 3, 2, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 5, 'C', 5, 'C5', 4, 2, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 5, 'C', 6, 'C6', 5, 2, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 5, 'D', 1, 'D1', 0, 3, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 5, 'D', 2, 'D2', 1, 3, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 5, 'D', 3, 'D3', 2, 3, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 5, 'D', 4, 'D4', 3, 3, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 5, 'D', 5, 'D5', 4, 3, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 5, 'D', 6, 'D6', 5, 3, true);
-- Rows E-H: Standard
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'E', 1, 'E1', 0, 4, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'E', 2, 'E2', 1, 4, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'E', 3, 'E3', 2, 4, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'E', 4, 'E4', 3, 4, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'E', 5, 'E5', 4, 4, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'E', 6, 'E6', 5, 4, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'F', 1, 'F1', 0, 5, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'F', 2, 'F2', 1, 5, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'F', 3, 'F3', 2, 5, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'F', 4, 'F4', 3, 5, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'F', 5, 'F5', 4, 5, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'F', 6, 'F6', 5, 5, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'G', 1, 'G1', 0, 6, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'G', 2, 'G2', 1, 6, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'G', 3, 'G3', 2, 6, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'G', 4, 'G4', 3, 6, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'G', 5, 'G5', 4, 6, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'G', 6, 'G6', 5, 6, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'H', 1, 'H1', 0, 7, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'H', 2, 'H2', 1, 7, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'H', 3, 'H3', 2, 7, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'H', 4, 'H4', 3, 7, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'H', 5, 'H5', 4, 7, true);
INSERT INTO seats (venue_id, category_id, row_label, col_number, label, position_x, position_y, active) VALUES (2, 6, 'H', 6, 'H6', 5, 7, true);

-- ============================================================
-- EVENTS
-- ============================================================

-- Movie 1 at Cinema Hall
INSERT INTO events (id, organiser_id, venue_id, title, description, event_type, poster_url, event_date, start_time, end_time, status)
VALUES (1, 2, 1, 'Inception: IMAX Experience', 'Experience Christopher Nolan''s mind-bending masterpiece in stunning IMAX format. A thief who steals corporate secrets through dream-sharing technology is given the inverse task of planting an idea into the mind of a C.E.O.', 'MOVIE', 'https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?w=600', '2026-09-15', '18:00', '21:00', 'PUBLISHED');

-- Movie 2 at Cinema Hall
INSERT INTO events (id, organiser_id, venue_id, title, description, event_type, poster_url, event_date, start_time, end_time, status)
VALUES (2, 2, 1, 'The Dark Knight Returns', 'The legendary conclusion to the Dark Knight trilogy. When Bane threatens Gotham City, Batman must rise from the shadows to protect the city he swore to defend.', 'MOVIE', 'https://images.unsplash.com/photo-1534809027769-b00d750a6bac?w=600', '2026-09-20', '20:00', '23:00', 'PUBLISHED');

-- Concert at Concert Arena
INSERT INTO events (id, organiser_id, venue_id, title, description, event_type, poster_url, event_date, start_time, end_time, status)
VALUES (3, 2, 2, 'Coldplay: Music of the Spheres', 'Coldplay brings their spectacular Music of the Spheres World Tour! Prepare for an unforgettable night of music, lights, and pure magic.', 'CONCERT', 'https://images.unsplash.com/photo-1470229722913-7c0e2dbbafd3?w=600', '2026-10-05', '19:00', '23:00', 'PUBLISHED');

-- Another Concert
INSERT INTO events (id, organiser_id, venue_id, title, description, event_type, poster_url, event_date, start_time, end_time, status)
VALUES (4, 2, 2, 'AR Rahman Live in Concert', 'The Mozart of Madras brings his magical compositions to life in this exclusive concert experience. Featuring his greatest hits spanning three decades.', 'CONCERT', 'https://images.unsplash.com/photo-1493225457124-a3eb161ffa5f?w=600', '2026-10-20', '18:30', '22:30', 'PUBLISHED');

-- ============================================================
-- EVENT SEATS (generated from venue seats)
-- ============================================================

-- Event 1 (Inception) - Cinema Hall seats with pricing
-- VIP: ₹500, Premium: ₹350, Standard: ₹200
INSERT INTO event_seats (event_id, seat_id, category_id, price, status) SELECT 1, s.id, s.category_id, CASE WHEN sc.name = 'VIP' THEN 500.00 WHEN sc.name = 'PREMIUM' THEN 350.00 ELSE 200.00 END, 'AVAILABLE' FROM seats s JOIN seat_categories sc ON s.category_id = sc.id WHERE s.venue_id = 1;

-- Event 2 (Dark Knight) - Cinema Hall seats
INSERT INTO event_seats (event_id, seat_id, category_id, price, status) SELECT 2, s.id, s.category_id, CASE WHEN sc.name = 'VIP' THEN 550.00 WHEN sc.name = 'PREMIUM' THEN 400.00 ELSE 250.00 END, 'AVAILABLE' FROM seats s JOIN seat_categories sc ON s.category_id = sc.id WHERE s.venue_id = 1;

-- Event 3 (Coldplay) - Concert Arena seats
INSERT INTO event_seats (event_id, seat_id, category_id, price, status) SELECT 3, s.id, s.category_id, CASE WHEN sc.name = 'VIP' THEN 5000.00 WHEN sc.name = 'PREMIUM' THEN 3000.00 ELSE 1500.00 END, 'AVAILABLE' FROM seats s JOIN seat_categories sc ON s.category_id = sc.id WHERE s.venue_id = 2;

-- Event 4 (AR Rahman) - Concert Arena seats
INSERT INTO event_seats (event_id, seat_id, category_id, price, status) SELECT 4, s.id, s.category_id, CASE WHEN sc.name = 'VIP' THEN 3000.00 WHEN sc.name = 'PREMIUM' THEN 2000.00 ELSE 1000.00 END, 'AVAILABLE' FROM seats s JOIN seat_categories sc ON s.category_id = sc.id WHERE s.venue_id = 2;

-- Reset sequences to avoid conflicts
SELECT setval('venues_id_seq', (SELECT MAX(id) FROM venues));
SELECT setval('seat_categories_id_seq', (SELECT MAX(id) FROM seat_categories));
SELECT setval('events_id_seq', (SELECT MAX(id) FROM events));
