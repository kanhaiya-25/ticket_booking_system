package com.ticketbooking.service;

import com.ticketbooking.dto.SeatHoldRequest;
import com.ticketbooking.dto.SeatHoldResponse;
import com.ticketbooking.entity.*;
import com.ticketbooking.exception.ApiException;
import com.ticketbooking.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Handles seat holds with pessimistic locking to prevent double-holds.
 *
 * Concurrency strategy:
 * 1. SELECT ... FOR UPDATE locks the EventSeat rows
 * 2. Only one transaction can modify a given seat at a time
 * 3. Unique constraint on seat_holds.event_seat_id is a second safety net
 * 4. @Version on EventSeat provides optimistic locking as a final backstop
 * 5. Seats are locked in ascending ID order to prevent deadlocks
 */
@Service
public class SeatHoldService {

    private static final Logger logger = LoggerFactory.getLogger(SeatHoldService.class);

    private final EventSeatRepository eventSeatRepository;
    private final SeatHoldRepository seatHoldRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Value("${app.seat-hold-minutes}")
    private int seatHoldMinutes;

    public SeatHoldService(EventSeatRepository eventSeatRepository,
                           SeatHoldRepository seatHoldRepository,
                           EventRepository eventRepository,
                           UserRepository userRepository,
                           SimpMessagingTemplate messagingTemplate) {
        this.eventSeatRepository = eventSeatRepository;
        this.seatHoldRepository = seatHoldRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Attempt to hold one or more seats for a customer.
     *
     * Atomicity: Either ALL seats are held, or NONE are.
     * Locking: Seats are locked in ascending ID order to prevent deadlocks.
     * Expiration: Any expired holds on the requested seats are cleaned up inline.
     */
    @Transactional
    public SeatHoldResponse holdSeats(SeatHoldRequest request, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException("User not found", "USER_NOT_FOUND", 404));

        Event event = eventRepository.findById(request.getEventId())
                .orElseThrow(() -> new ApiException("Event not found", "EVENT_NOT_FOUND", 404));

        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new ApiException("Event is not available for booking", "EVENT_UNAVAILABLE", 400);
        }

        // Release any existing holds by this user for this event first
        List<SeatHold> existingHolds = seatHoldRepository.findByUserIdAndEventId(userId, event.getId());
        List<Map<String, Object>> releasedUpdates = new ArrayList<>();
        for (SeatHold hold : existingHolds) {
            hold.getEventSeat().setStatus(SeatStatus.AVAILABLE);
            eventSeatRepository.save(hold.getEventSeat());
            seatHoldRepository.delete(hold);
            releasedUpdates.add(Map.of(
                    "eventSeatId", hold.getEventSeat().getId(),
                    "seatLabel", hold.getEventSeat().getSeat().getLabel(),
                    "status", "AVAILABLE"
            ));
        }

        // Sort seat IDs ascending to prevent deadlocks
        List<Long> sortedSeatIds = request.getEventSeatIds().stream()
                .sorted()
                .collect(Collectors.toList());

        // PESSIMISTIC LOCK: SELECT ... FOR UPDATE
        List<EventSeat> eventSeats = eventSeatRepository.findByIdsForUpdate(sortedSeatIds);

        if (eventSeats.size() != sortedSeatIds.size()) {
            throw new ApiException("One or more seats not found", "SEAT_NOT_FOUND", 404);
        }

        // Verify all seats belong to the requested event
        for (EventSeat es : eventSeats) {
            if (!es.getEvent().getId().equals(request.getEventId())) {
                throw new ApiException("Seat does not belong to this event", "INVALID_SEAT", 400);
            }
        }

        // Check all seats are available (handle expired holds inline)
        List<String> unavailableSeats = new ArrayList<>();
        for (EventSeat es : eventSeats) {
            if (es.getStatus() == SeatStatus.HELD) {
                // Check if the hold is expired — if so, clean it up inline
                Optional<SeatHold> existingHold = seatHoldRepository.findByEventSeatId(es.getId());
                if (existingHold.isPresent() && existingHold.get().isExpired()) {
                    seatHoldRepository.delete(existingHold.get());
                    es.setStatus(SeatStatus.AVAILABLE);
                    eventSeatRepository.save(es);
                    logger.debug("Cleaned up expired hold on seat {} inline", es.getSeat().getLabel());
                } else {
                    unavailableSeats.add(es.getSeat().getLabel());
                }
            } else if (es.getStatus() != SeatStatus.AVAILABLE) {
                unavailableSeats.add(es.getSeat().getLabel());
            }
        }

        if (!unavailableSeats.isEmpty()) {
            String msg = unavailableSeats.size() == 1
                    ? "Seat " + unavailableSeats.get(0) + " was just selected by another customer."
                    : "Seats " + String.join(", ", unavailableSeats) + " are no longer available.";
            throw new ApiException(msg, "SEAT_UNAVAILABLE", 409);
        }

        // All seats are available and locked — create holds
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(seatHoldMinutes);
        List<Long> heldSeatIds = new ArrayList<>();
        List<Map<String, Object>> heldUpdates = new ArrayList<>();

        for (EventSeat es : eventSeats) {
            es.setStatus(SeatStatus.HELD);
            eventSeatRepository.save(es);

            SeatHold hold = new SeatHold(es, user, expiresAt);
            seatHoldRepository.save(hold);

            heldSeatIds.add(es.getId());
            heldUpdates.add(Map.of(
                    "eventSeatId", es.getId(),
                    "seatLabel", es.getSeat().getLabel(),
                    "status", "HELD"
            ));
        }

        // Broadcast ALL updates AFTER commit
        final Long eventId = event.getId();
        List<Map<String, Object>> allUpdates = new ArrayList<>(releasedUpdates);
        allUpdates.addAll(heldUpdates);
        broadcastAfterCommit(eventId, allUpdates);

        logger.info("User {} held {} seats for event {} (expires: {})",
                userId, heldSeatIds.size(), event.getId(), expiresAt);

        SeatHoldResponse response = new SeatHoldResponse();
        response.setSuccess(true);
        response.setMessage("Seats held successfully");
        response.setEventId(event.getId());
        response.setHeldSeatIds(heldSeatIds);
        response.setExpiresAt(expiresAt);
        response.setRemainingSeconds(ChronoUnit.SECONDS.between(LocalDateTime.now(), expiresAt));
        return response;
    }

    /**
     * Release all holds for a user on a specific event.
     */
    @Transactional
    public void releaseHolds(Long eventId, Long userId) {
        List<SeatHold> holds = seatHoldRepository.findByUserIdAndEventId(userId, eventId);
        List<Map<String, Object>> updates = new ArrayList<>();

        for (SeatHold hold : holds) {
            EventSeat eventSeat = hold.getEventSeat();
            eventSeat.setStatus(SeatStatus.AVAILABLE);
            eventSeatRepository.save(eventSeat);
            seatHoldRepository.delete(hold);
            updates.add(Map.of(
                    "eventSeatId", eventSeat.getId(),
                    "seatLabel", eventSeat.getSeat().getLabel(),
                    "status", "AVAILABLE"
            ));
        }

        broadcastAfterCommit(eventId, updates);
        logger.info("Released {} holds for user {} on event {}", holds.size(), userId, eventId);
    }

    /**
     * Get active holds for a user on a specific event.
     */
    public List<SeatHold> getUserHolds(Long userId, Long eventId) {
        return seatHoldRepository.findByUserIdAndEventId(userId, eventId);
    }

    /**
     * Broadcast seat updates AFTER the current transaction commits.
     */
    private void broadcastAfterCommit(Long eventId, List<Map<String, Object>> updates) {
        if (updates.isEmpty()) return;
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    for (Map<String, Object> update : updates) {
                        Map<String, Object> msg = new HashMap<>(update);
                        msg.put("timestamp", System.currentTimeMillis());
                        messagingTemplate.convertAndSend("/topic/events/" + eventId + "/seats", msg);
                    }
                }
            });
        }
    }
}
