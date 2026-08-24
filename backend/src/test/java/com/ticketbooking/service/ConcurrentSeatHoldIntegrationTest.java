package com.ticketbooking.service;

import com.ticketbooking.dto.SeatHoldRequest;
import com.ticketbooking.dto.SeatHoldResponse;
import com.ticketbooking.entity.*;
import com.ticketbooking.exception.ApiException;
import com.ticketbooking.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for concurrent seat holding.
 * Uses Testcontainers to run against a real PostgreSQL instance.
 *
 * Critical invariant: When N threads try to hold the same seat simultaneously,
 * exactly 1 must succeed and N-1 must receive a SEAT_UNAVAILABLE error.
 */
@SpringBootTest
@Testcontainers
class ConcurrentSeatHoldIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("ticket_booking_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("app.seat-hold-minutes", () -> "10");
        registry.add("app.waitlist-offer-minutes", () -> "5");
        registry.add("app.frontend-url", () -> "http://localhost:5173");
        registry.add("app.email.enabled", () -> "false");
    }

    @Autowired
    private SeatHoldService seatHoldService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private VenueRepository venueRepository;

    @Autowired
    private EventSeatRepository eventSeatRepository;

    @Autowired
    private SeatRepository seatRepository;

    @Autowired
    private SeatCategoryRepository categoryRepository;

    @Autowired
    private SeatHoldRepository seatHoldRepository;

    private Long testEventId;
    private Long testSeatId; // The contested seat
    private List<Long> testUserIds;

    @BeforeEach
    @Transactional
    void setup() {
        // Clear state
        seatHoldRepository.deleteAll();
        eventSeatRepository.deleteAll();

        // Create venue
        Venue venue = new Venue();
        venue.setName("Test Arena");
        venue.setAddress("123 Test St");
        venue.setCity("Testville");
        venue.setState("TS");
        venue.setTotalCapacity(100);
        venue = venueRepository.save(venue);

        // Create category
        SeatCategory category = new SeatCategory();
        category.setVenue(venue);
        category.setName("General");
        category.setColorCode("#666666");
        category.setSortOrder(0);
        category = categoryRepository.save(category);

        // Create event
        User organiser = new User();
        organiser.setEmail("organiser-" + System.currentTimeMillis() + "@test.com");
        organiser.setPasswordHash("$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Ze6y");
        organiser.setFirstName("Org");
        organiser.setLastName("Test");
        organiser.setRole(Role.ORGANISER);
        organiser = userRepository.save(organiser);

        Event event = new Event();
        event.setOrganiser(organiser);
        event.setVenue(venue);
        event.setTitle("Concurrent Test Event");
        event.setEventType(EventType.CONCERT);
        event.setEventDate(LocalDate.now().plusDays(30));
        event.setStartTime(LocalTime.of(19, 0));
        event.setStatus(EventStatus.PUBLISHED);
        event = eventRepository.save(event);
        testEventId = event.getId();

        // Create ONE contested seat
        Seat seat = new Seat();
        seat.setVenue(venue);
        seat.setCategory(category);
        seat.setLabel("A1");
        seat.setRowLabel("A");
        seat.setColNumber(1);
        seat = seatRepository.save(seat);

        EventSeat eventSeat = new EventSeat();
        eventSeat.setEvent(event);
        eventSeat.setSeat(seat);
        eventSeat.setCategory(category);
        eventSeat.setPrice(BigDecimal.valueOf(100.00));
        eventSeat.setStatus(SeatStatus.AVAILABLE);
        eventSeat = eventSeatRepository.save(eventSeat);
        testSeatId = eventSeat.getId();

        // Create 20 test users
        testUserIds = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            User user = new User();
            user.setEmail("user" + i + "-" + System.currentTimeMillis() + "@test.com");
            user.setPasswordHash("$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Ze6y");
            user.setFirstName("User");
            user.setLastName(String.valueOf(i));
            user.setRole(Role.CUSTOMER);
            testUserIds.add(userRepository.save(user).getId());
        }
    }

    @Test
    @DisplayName("Exactly 1 of 20 concurrent hold attempts must succeed — seat must not be double-held")
    void concurrentHoldAttempts_exactlyOneSucceeds() throws InterruptedException {
        int concurrentUsers = 20;
        CountDownLatch startGate = new CountDownLatch(1); // All start simultaneously
        CountDownLatch done = new CountDownLatch(concurrentUsers);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        ExecutorService pool = Executors.newFixedThreadPool(concurrentUsers);

        for (int i = 0; i < concurrentUsers; i++) {
            final Long userId = testUserIds.get(i);
            pool.submit(() -> {
                try {
                    startGate.await(); // Wait for all threads to be ready
                    SeatHoldRequest request = new SeatHoldRequest();
                    request.setEventId(testEventId);
                    request.setEventSeatIds(List.of(testSeatId));
                    seatHoldService.holdSeats(request, userId);
                    successCount.incrementAndGet();
                } catch (ApiException e) {
                    if ("SEAT_UNAVAILABLE".equals(e.getErrorCode())) {
                        failureCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    // Other errors (deadlock retry etc.) — count as failure
                    failureCount.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }

        startGate.countDown(); // FIRE — all threads start simultaneously
        done.await(30, TimeUnit.SECONDS);
        pool.shutdown();

        // THE CRITICAL INVARIANT:
        assertThat(successCount.get())
                .as("Exactly 1 thread should have successfully held the seat")
                .isEqualTo(1);

        assertThat(failureCount.get())
                .as("Remaining 19 threads should have received SEAT_UNAVAILABLE")
                .isEqualTo(19);

        // Verify seat is in HELD state exactly once
        EventSeat seat = eventSeatRepository.findById(testSeatId).orElseThrow();
        assertThat(seat.getStatus()).isEqualTo(SeatStatus.HELD);

        // Verify exactly 1 hold record exists
        long holdCount = seatHoldRepository.count();
        assertThat(holdCount).isEqualTo(1);
    }

    @Test
    @DisplayName("Expired hold must be cleaned up inline when another customer attempts to hold")
    void expiredHoldIsCleanedUpInline() throws Exception {
        // First user holds the seat
        SeatHoldRequest request1 = new SeatHoldRequest();
        request1.setEventId(testEventId);
        request1.setEventSeatIds(List.of(testSeatId));

        Long user1 = testUserIds.get(0);
        SeatHoldResponse holdResponse = seatHoldService.holdSeats(request1, user1);
        assertThat(holdResponse.isSuccess()).isTrue();

        // Manually expire the hold by updating the DB record
        SeatHold hold = seatHoldRepository.findAll().stream()
                .filter(h -> h.getEventSeat().getId().equals(testSeatId))
                .findFirst().orElseThrow();
        hold.setExpiresAt(java.time.LocalDateTime.now().minusMinutes(1));
        seatHoldRepository.save(hold);

        // Second user should now succeed because the hold is expired
        Long user2 = testUserIds.get(1);
        SeatHoldRequest request2 = new SeatHoldRequest();
        request2.setEventId(testEventId);
        request2.setEventSeatIds(List.of(testSeatId));

        SeatHoldResponse response2 = seatHoldService.holdSeats(request2, user2);
        assertThat(response2.isSuccess()).isTrue();

        // Verify old hold removed and new one created
        assertThat(seatHoldRepository.findAll()).hasSize(1);
        assertThat(seatHoldRepository.findAll().get(0).getUser().getId()).isEqualTo(user2);
    }
}
