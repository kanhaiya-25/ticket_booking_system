package com.ticketbooking.service;

import com.ticketbooking.dto.WaitlistResponse;
import com.ticketbooking.entity.*;
import com.ticketbooking.exception.ApiException;
import com.ticketbooking.repository.*;
import com.ticketbooking.util.BookingReferenceGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Handles waitlist management, offer creation, and automatic reassignment.
 *
 * Key design decisions:
 * - Waitlist offers use OFFERED seat status (distinct from HELD for checkout holds)
 * - Pessimistic locking on EventSeat + WaitlistEntry prevents concurrent assignment
 * - Offers have a separate expiration path from normal holds
 * - WebSocket broadcasts happen AFTER transaction commit
 */
@Service
public class WaitlistService {

    private static final Logger logger = LoggerFactory.getLogger(WaitlistService.class);

    private final WaitlistEntryRepository waitlistEntryRepository;
    private final WaitlistOfferRepository waitlistOfferRepository;
    private final EventSeatRepository eventSeatRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final SeatCategoryRepository categoryRepository;
    private final BookingRepository bookingRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final EmailService emailService;
    private final QrCodeService qrCodeService;

    @Value("${app.waitlist-offer-minutes}")
    private int waitlistOfferMinutes;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    public WaitlistService(WaitlistEntryRepository waitlistEntryRepository,
                           WaitlistOfferRepository waitlistOfferRepository,
                           EventSeatRepository eventSeatRepository,
                           EventRepository eventRepository,
                           UserRepository userRepository,
                           SeatCategoryRepository categoryRepository,
                           BookingRepository bookingRepository,
                           BookingSeatRepository bookingSeatRepository,
                           SimpMessagingTemplate messagingTemplate,
                           EmailService emailService,
                           QrCodeService qrCodeService) {
        this.waitlistEntryRepository = waitlistEntryRepository;
        this.waitlistOfferRepository = waitlistOfferRepository;
        this.eventSeatRepository = eventSeatRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.bookingRepository = bookingRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.messagingTemplate = messagingTemplate;
        this.emailService = emailService;
        this.qrCodeService = qrCodeService;
    }

    /**
     * Join the waitlist for a specific event and category.
     * Validates the category is actually sold out before allowing join.
     */
    @Transactional
    public WaitlistResponse joinWaitlist(Long eventId, Long categoryId, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException("User not found", "USER_NOT_FOUND", 404));

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ApiException("Event not found", "EVENT_NOT_FOUND", 404));

        SeatCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ApiException("Category not found", "CATEGORY_NOT_FOUND", 404));

        // Check if already on waitlist (enforced by partial unique index too)
        Optional<WaitlistEntry> existing = waitlistEntryRepository
                .findActiveByUserAndEventAndCategory(userId, eventId, categoryId);
        if (existing.isPresent()) {
            throw new ApiException("You are already on the waitlist for this category", "ALREADY_WAITLISTED", 409);
        }

        // Verify category is actually sold out
        long availableInCategory = eventSeatRepository.countByEventIdAndCategoryIdAndStatus(
                eventId, categoryId, SeatStatus.AVAILABLE);
        if (availableInCategory > 0) {
            throw new ApiException("Seats are still available in this category. Please select a seat instead.",
                    "SEATS_AVAILABLE", 400);
        }

        WaitlistEntry entry = new WaitlistEntry(user, event, category);
        entry = waitlistEntryRepository.save(entry);

        long position = waitlistEntryRepository.getPositionInQueue(eventId, categoryId, entry.getId()) + 1;

        logger.info("User {} joined waitlist for event {} category {} at position {}",
                userId, eventId, category.getName(), position);

        return toResponse(entry, position);
    }

    /**
     * Get waitlist entries for a user.
     */
    public List<WaitlistResponse> getUserWaitlistEntries(Long userId) {
        List<WaitlistEntry> entries = waitlistEntryRepository.findByUserIdWithDetails(userId);
        List<WaitlistResponse> responses = new ArrayList<>();

        for (WaitlistEntry entry : entries) {
            long position = 0;
            if (entry.getStatus() == WaitlistStatus.WAITING) {
                position = waitlistEntryRepository.getPositionInQueue(
                        entry.getEvent().getId(), entry.getCategory().getId(), entry.getId()) + 1;
            }
            WaitlistResponse response = toResponse(entry, position);

            // Attach offer info if status is OFFERED
            if (entry.getStatus() == WaitlistStatus.OFFERED) {
                // Find the pending offer for this entry
                // We'll look it up through a query
                waitlistOfferRepository.findPendingByWaitlistEntryId(entry.getId())
                        .ifPresent(offer -> {
                            WaitlistResponse.OfferInfo offerInfo = new WaitlistResponse.OfferInfo();
                            offerInfo.setToken(offer.getToken());
                            offerInfo.setSeatLabel(offer.getEventSeat().getSeat().getLabel());
                            offerInfo.setExpiresAt(offer.getExpiresAt());
                            offerInfo.setStatus(offer.getStatus().name());
                            response.setOffer(offerInfo);
                        });
            }

            responses.add(response);
        }

        return responses;
    }

    /**
     * Cancel a waitlist entry.
     */
    @Transactional
    public void cancelWaitlist(Long entryId, Long userId) {
        WaitlistEntry entry = waitlistEntryRepository.findById(entryId)
                .orElseThrow(() -> new ApiException("Waitlist entry not found", "WAITLIST_NOT_FOUND", 404));

        if (!entry.getUser().getId().equals(userId)) {
            throw new ApiException("You can only cancel your own waitlist entries", "FORBIDDEN", 403);
        }

        if (entry.getStatus() == WaitlistStatus.WAITING) {
            entry.setStatus(WaitlistStatus.CANCELLED);
            waitlistEntryRepository.save(entry);
        } else if (entry.getStatus() == WaitlistStatus.OFFERED) {
            // Also cancel any pending offer and release the seat
            entry.setStatus(WaitlistStatus.CANCELLED);
            waitlistEntryRepository.save(entry);

            waitlistOfferRepository.findPendingByWaitlistEntryId(entryId).ifPresent(offer -> {
                offer.setStatus(OfferStatus.EXPIRED);
                waitlistOfferRepository.save(offer);

                // Release the offered seat
                EventSeat seat = eventSeatRepository.findByIdForUpdate(offer.getEventSeat().getId()).orElse(null);
                if (seat != null && seat.getStatus() == SeatStatus.OFFERED) {
                    seat.setStatus(SeatStatus.AVAILABLE);
                    eventSeatRepository.save(seat);
                    broadcastAfterCommit(seat.getEvent().getId(), seat.getId(), "AVAILABLE", seat.getSeat().getLabel());

                    // Try next customer
                    processWaitlistForSeat(seat);
                }
            });
        } else {
            throw new ApiException("Cannot cancel this waitlist entry", "INVALID_STATUS", 400);
        }

        logger.info("User {} cancelled waitlist entry {}", userId, entryId);
    }

    /**
     * Process waitlist when a seat becomes available (called after cancellation).
     * Uses pessimistic locking to ensure only one customer gets offered a given seat.
     *
     * IMPORTANT: The seat must already be AVAILABLE and locked by the caller's transaction,
     * OR this method will lock it itself.
     */
    @Transactional
    public void processWaitlistForSeat(EventSeat eventSeat) {
        Long eventId = eventSeat.getEvent().getId();
        Long categoryId = eventSeat.getCategory().getId();

        // Lock the seat
        EventSeat lockedSeat = eventSeatRepository.findByIdForUpdate(eventSeat.getId())
                .orElse(null);

        if (lockedSeat == null || lockedSeat.getStatus() != SeatStatus.AVAILABLE) {
            return; // Seat is no longer available — another worker got here first
        }

        // Lock and get waiting customers (FIFO order)
        List<WaitlistEntry> waitingCustomers = waitlistEntryRepository
                .findWaitingByEventAndCategoryForUpdate(eventId, categoryId);

        if (waitingCustomers.isEmpty()) {
            logger.debug("No waitlist customers for event {} category {}", eventId, categoryId);
            return;
        }

        WaitlistEntry nextCustomer = waitingCustomers.get(0);

        // Create offer with cryptographically secure token
        String token = UUID.randomUUID().toString();
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(waitlistOfferMinutes);

        WaitlistOffer offer = new WaitlistOffer(nextCustomer, lockedSeat, token, expiresAt);
        waitlistOfferRepository.save(offer);

        // Update waitlist entry status
        nextCustomer.setStatus(WaitlistStatus.OFFERED);
        waitlistEntryRepository.save(nextCustomer);

        // Mark seat as OFFERED (distinct from HELD)
        lockedSeat.setStatus(SeatStatus.OFFERED);
        eventSeatRepository.save(lockedSeat);

        // Broadcast AFTER commit
        broadcastAfterCommit(eventId, lockedSeat.getId(), "OFFERED", lockedSeat.getSeat().getLabel());

        logger.info("Waitlist offer created: user={} seat={} token={} expires={}",
                nextCustomer.getUser().getId(), lockedSeat.getSeat().getLabel(), token, expiresAt);

        // Send offer email after commit
        final User offerUser = nextCustomer.getUser();
        final Event offerEvent = nextCustomer.getEvent();
        final String seatLabel = lockedSeat.getSeat().getLabel();
        registerAfterCommit(() ->
            emailService.sendWaitlistOfferAsync(offerUser, offerEvent, seatLabel, token, expiresAt, frontendUrl)
        );
    }

    /**
     * Accept a waitlist offer and complete the booking.
     */
    @Transactional
    public Map<String, Object> acceptOffer(String token) {
        WaitlistOffer offer = waitlistOfferRepository.findByTokenWithDetails(token)
                .orElseThrow(() -> new ApiException("Invalid or expired offer link", "INVALID_OFFER", 404));

        if (offer.getStatus() != OfferStatus.PENDING) {
            throw new ApiException("This offer is no longer valid", "OFFER_EXPIRED", 400);
        }

        if (offer.isExpired()) {
            offer.setStatus(OfferStatus.EXPIRED);
            waitlistOfferRepository.save(offer);
            throw new ApiException("This offer has expired", "OFFER_EXPIRED", 400);
        }

        // Lock the seat
        EventSeat eventSeat = eventSeatRepository.findByIdForUpdate(offer.getEventSeat().getId())
                .orElseThrow(() -> new ApiException("Seat not found", "SEAT_NOT_FOUND", 404));

        if (eventSeat.getStatus() != SeatStatus.OFFERED) {
            throw new ApiException("This seat is no longer available for this offer", "SEAT_UNAVAILABLE", 409);
        }

        WaitlistEntry entry = offer.getWaitlistEntry();
        User user = entry.getUser();
        Event event = entry.getEvent();

        // Create booking
        String reference = BookingReferenceGenerator.generate();
        while (bookingRepository.findByReference(reference).isPresent()) {
            reference = BookingReferenceGenerator.generate();
        }

        Booking booking = new Booking();
        booking.setReference(reference);
        booking.setUser(user);
        booking.setEvent(event);
        booking.setTotalAmount(eventSeat.getPrice());
        booking.setStatus(BookingStatus.CONFIRMED);

        String qrData = qrCodeService.generateQrCodeBase64(reference);
        booking.setQrCodeData(qrData);
        booking = bookingRepository.save(booking);

        BookingSeat bookingSeat = new BookingSeat(booking, eventSeat, eventSeat.getPrice());
        bookingSeatRepository.save(bookingSeat);

        // OFFERED → BOOKED
        eventSeat.setStatus(SeatStatus.BOOKED);
        eventSeatRepository.save(eventSeat);

        // Update offer and entry status
        offer.setStatus(OfferStatus.ACCEPTED);
        waitlistOfferRepository.save(offer);
        entry.setStatus(WaitlistStatus.FULFILLED);
        waitlistEntryRepository.save(entry);

        broadcastAfterCommit(event.getId(), eventSeat.getId(), "BOOKED", eventSeat.getSeat().getLabel());

        logger.info("Waitlist offer accepted: user={} seat={} event='{}' ref={}",
                user.getId(), eventSeat.getSeat().getLabel(), event.getTitle(), reference);

        // Send confirmation email after commit
        final Booking finalBooking = booking;
        registerAfterCommit(() ->
            emailService.sendBookingConfirmationAsync(finalBooking, user, event, List.of(bookingSeat))
        );

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("bookingReference", booking.getReference());
        result.put("message", "Booking confirmed successfully!");
        return result;
    }

    private WaitlistResponse toResponse(WaitlistEntry entry, long position) {
        WaitlistResponse response = new WaitlistResponse();
        response.setId(entry.getId());
        response.setEventId(entry.getEvent().getId());
        response.setEventTitle(entry.getEvent().getTitle());
        response.setCategoryId(entry.getCategory().getId());
        response.setCategoryName(entry.getCategory().getName());
        response.setStatus(entry.getStatus().name());
        response.setPosition(position);
        response.setCreatedAt(entry.getCreatedAt());
        return response;
    }

    /**
     * Broadcast seat update AFTER the current transaction commits.
     * Prevents clients from seeing uncommitted state.
     */
    private void broadcastAfterCommit(Long eventId, Long eventSeatId, String status, String seatLabel) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    Map<String, Object> update = new HashMap<>();
                    update.put("eventSeatId", eventSeatId);
                    update.put("seatLabel", seatLabel);
                    update.put("status", status);
                    update.put("timestamp", System.currentTimeMillis());
                    messagingTemplate.convertAndSend("/topic/events/" + eventId + "/seats", update);
                }
            });
        }
    }

    /**
     * Register a callback to execute after the current transaction commits.
     */
    private void registerAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
