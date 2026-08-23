package com.ticketbooking.service;

import com.ticketbooking.dto.*;
import com.ticketbooking.entity.*;
import com.ticketbooking.exception.ApiException;
import com.ticketbooking.repository.*;
import com.ticketbooking.util.BookingReferenceGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class BookingService {

    private static final Logger logger = LoggerFactory.getLogger(BookingService.class);

    private final BookingRepository bookingRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final EventSeatRepository eventSeatRepository;
    private final SeatHoldRepository seatHoldRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final QrCodeService qrCodeService;
    private final EmailService emailService;
    private final WaitlistService waitlistService;

    public BookingService(BookingRepository bookingRepository,
                          BookingSeatRepository bookingSeatRepository,
                          EventSeatRepository eventSeatRepository,
                          SeatHoldRepository seatHoldRepository,
                          EventRepository eventRepository,
                          UserRepository userRepository,
                          SimpMessagingTemplate messagingTemplate,
                          QrCodeService qrCodeService,
                          EmailService emailService,
                          WaitlistService waitlistService) {
        this.bookingRepository = bookingRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.eventSeatRepository = eventSeatRepository;
        this.seatHoldRepository = seatHoldRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
        this.qrCodeService = qrCodeService;
        this.emailService = emailService;
        this.waitlistService = waitlistService;
    }

    /**
     * Confirm a booking from held seats.
     *
     * Transaction flow:
     * 1. Lock all event seats (sorted by ID to prevent deadlocks)
     * 2. Verify each seat is HELD, hold belongs to user, hold not expired
     * 3. Create booking + booking seats
     * 4. Mark seats BOOKED, delete holds
     * 5. COMMIT
     * 6. After commit: send email + broadcast updates
     *
     * Server calculates the total price from EventSeat.price — never trusts client.
     */
    @Transactional
    public BookingResponse confirmBooking(BookingRequest request, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException("User not found", "USER_NOT_FOUND", 404));

        Event event = eventRepository.findById(request.getEventId())
                .orElseThrow(() -> new ApiException("Event not found", "EVENT_NOT_FOUND", 404));

        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new ApiException("Event is not available for booking", "EVENT_UNAVAILABLE", 400);
        }

        // Sort to prevent deadlocks
        List<Long> sortedIds = request.getEventSeatIds().stream().sorted().collect(Collectors.toList());

        // PESSIMISTIC LOCK
        List<EventSeat> eventSeats = eventSeatRepository.findByIdsForUpdate(sortedIds);

        if (eventSeats.size() != sortedIds.size()) {
            throw new ApiException("One or more seats not found", "SEAT_NOT_FOUND", 404);
        }

        // Verify holds belong to this user and haven't expired
        for (EventSeat es : eventSeats) {
            if (!es.getEvent().getId().equals(request.getEventId())) {
                throw new ApiException("Seat does not belong to this event", "INVALID_SEAT", 400);
            }

            if (es.getStatus() != SeatStatus.HELD) {
                throw new ApiException("Seat " + es.getSeat().getLabel() + " is not held for checkout",
                        "SEAT_NOT_HELD", 400);
            }

            SeatHold hold = seatHoldRepository.findByEventSeatId(es.getId())
                    .orElseThrow(() -> new ApiException("Hold record not found — your reservation may have expired",
                            "HOLD_NOT_FOUND", 400));

            if (!hold.getUser().getId().equals(userId)) {
                throw new ApiException("Seat " + es.getSeat().getLabel() + " is held by another customer",
                        "UNAUTHORIZED_HOLD", 403);
            }

            if (hold.isExpired()) {
                throw new ApiException("Your seat reservation has expired. Please select your seats again.",
                        "HOLD_EXPIRED", 400);
            }
        }

        // All validations passed — create booking
        String reference = BookingReferenceGenerator.generate();
        while (bookingRepository.findByReference(reference).isPresent()) {
            reference = BookingReferenceGenerator.generate();
        }

        // Server calculates total from seat prices (never trusts client)
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (EventSeat es : eventSeats) {
            totalAmount = totalAmount.add(es.getPrice());
        }

        // Generate QR code
        String qrData = qrCodeService.generateQrCodeBase64(reference);

        Booking booking = new Booking();
        booking.setReference(reference);
        booking.setUser(user);
        booking.setEvent(event);
        booking.setTotalAmount(totalAmount);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setQrCodeData(qrData);
        booking = bookingRepository.save(booking);

        // Create booking seats and update seat status
        List<BookingSeat> bookingSeats = new ArrayList<>();
        List<Map<String, Object>> seatUpdates = new ArrayList<>();

        for (EventSeat es : eventSeats) {
            BookingSeat bs = new BookingSeat(booking, es, es.getPrice());
            bookingSeatRepository.save(bs);
            bookingSeats.add(bs);

            // HELD → BOOKED
            es.setStatus(SeatStatus.BOOKED);
            eventSeatRepository.save(es);

            // Remove hold
            seatHoldRepository.findByEventSeatId(es.getId()).ifPresent(seatHoldRepository::delete);

            seatUpdates.add(Map.of(
                    "eventSeatId", es.getId(),
                    "seatLabel", es.getSeat().getLabel(),
                    "status", "BOOKED"
            ));
        }

        booking.setBookingSeats(bookingSeats);

        logger.info("Booking {} confirmed: user={} seats={} event='{}' total={}",
                reference, userId, eventSeats.size(), event.getTitle(), totalAmount);

        // After commit: broadcast + email
        final Long eventId = event.getId();
        final Booking finalBooking = booking;
        final User finalUser = user;
        final Event finalEvent = event;
        final List<BookingSeat> finalSeats = bookingSeats;

        registerAfterCommit(() -> {
            for (Map<String, Object> update : seatUpdates) {
                Map<String, Object> msg = new HashMap<>(update);
                msg.put("timestamp", System.currentTimeMillis());
                messagingTemplate.convertAndSend("/topic/events/" + eventId + "/seats", msg);
            }
            emailService.sendBookingConfirmationAsync(finalBooking, finalUser, finalEvent, finalSeats);
        });

        return toResponse(booking, event, user);
    }

    /**
     * Cancel a booking.
     *
     * Transaction flow:
     * 1. Lock booking's event seats
     * 2. Mark booking CANCELLED
     * 3. Release seats (BOOKED → AVAILABLE)
     * 4. Process waitlist for each freed seat (within same transaction to prevent race)
     * 5. COMMIT
     */
    @Transactional
    public BookingResponse cancelBooking(Long bookingId, Long userId) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ApiException("Booking not found", "BOOKING_NOT_FOUND", 404));

        if (!booking.getUser().getId().equals(userId)) {
            throw new ApiException("You can only cancel your own bookings", "FORBIDDEN", 403);
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ApiException("Booking is already cancelled", "ALREADY_CANCELLED", 400);
        }

        // Check if event date has passed
        if (booking.getEvent().getEventDate().isBefore(java.time.LocalDate.now())) {
            throw new ApiException("Cannot cancel a booking for a past event", "CANCELLATION_NOT_ALLOWED", 400);
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(LocalDateTime.now());
        bookingRepository.save(booking);

        // Release seats and trigger waitlist
        List<BookingSeat> bookingSeats = bookingSeatRepository.findByBookingIdWithDetails(bookingId);
        List<Map<String, Object>> seatUpdates = new ArrayList<>();

        for (BookingSeat bs : bookingSeats) {
            EventSeat eventSeat = eventSeatRepository.findByIdForUpdate(bs.getEventSeat().getId())
                    .orElse(null);
            if (eventSeat != null && eventSeat.getStatus() == SeatStatus.BOOKED) {
                eventSeat.setStatus(SeatStatus.AVAILABLE);
                eventSeatRepository.save(eventSeat);

                seatUpdates.add(Map.of(
                        "eventSeatId", eventSeat.getId(),
                        "seatLabel", eventSeat.getSeat().getLabel(),
                        "status", "AVAILABLE"
                ));

                // Trigger waitlist assignment within the same transaction
                // processWaitlistForSeat will lock the seat again and may change it to OFFERED
                waitlistService.processWaitlistForSeat(eventSeat);
            }
        }

        // Broadcast remaining AVAILABLE seats after commit (OFFERED ones are handled by waitlistService)
        final Long eventId = booking.getEvent().getId();
        registerAfterCommit(() -> {
            for (Map<String, Object> update : seatUpdates) {
                // Re-check: if waitlist claimed it, it will broadcast OFFERED in its own afterCommit
                Map<String, Object> msg = new HashMap<>(update);
                msg.put("timestamp", System.currentTimeMillis());
                messagingTemplate.convertAndSend("/topic/events/" + eventId + "/seats", msg);
            }
        });

        logger.info("Booking {} cancelled by user {}", booking.getReference(), userId);
        return toResponse(booking, booking.getEvent(), booking.getUser());
    }

    public BookingResponse getBooking(Long bookingId, Long userId) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ApiException("Booking not found", "BOOKING_NOT_FOUND", 404));

        if (!booking.getUser().getId().equals(userId)) {
            throw new ApiException("You can only view your own bookings", "FORBIDDEN", 403);
        }

        return toResponse(booking, booking.getEvent(), booking.getUser());
    }

    public BookingResponse getBookingByReference(String reference, Long userId) {
        Booking booking = bookingRepository.findByReferenceWithDetails(reference)
                .orElseThrow(() -> new ApiException("Booking not found", "BOOKING_NOT_FOUND", 404));

        if (!booking.getUser().getId().equals(userId)) {
            throw new ApiException("You can only view your own bookings", "FORBIDDEN", 403);
        }

        return toResponse(booking, booking.getEvent(), booking.getUser());
    }

    public Page<BookingResponse> getUserBookings(Long userId, Pageable pageable) {
        return bookingRepository.findByUserId(userId, pageable)
                .map(b -> {
                    Booking full = bookingRepository.findByIdWithDetails(b.getId()).orElse(b);
                    return toResponse(full, full.getEvent(), full.getUser());
                });
    }

    public Page<BookingResponse> getEventBookings(Long eventId, Long organiserId, Pageable pageable) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ApiException("Event not found", "EVENT_NOT_FOUND", 404));

        if (!event.getOrganiser().getId().equals(organiserId)) {
            throw new ApiException("You can only view bookings for your own events", "FORBIDDEN", 403);
        }

        return bookingRepository.findByEventId(eventId, pageable)
                .map(b -> {
                    Booking full = bookingRepository.findByIdWithDetails(b.getId()).orElse(b);
                    return toResponse(full, full.getEvent(), full.getUser());
                });
    }

    public BigDecimal getEventRevenue(Long eventId) {
        return bookingRepository.sumRevenueByEventId(eventId);
    }

    private BookingResponse toResponse(Booking booking, Event event, User user) {
        BookingResponse response = new BookingResponse();
        response.setId(booking.getId());
        response.setReference(booking.getReference());
        response.setStatus(booking.getStatus().name());
        response.setTotalAmount(booking.getTotalAmount());
        response.setQrCodeData(booking.getQrCodeData());
        response.setCreatedAt(booking.getCreatedAt());
        response.setCancelledAt(booking.getCancelledAt());

        BookingResponse.EventInfo eventInfo = new BookingResponse.EventInfo();
        eventInfo.setId(event.getId());
        eventInfo.setTitle(event.getTitle());
        eventInfo.setEventType(event.getEventType().name());
        eventInfo.setEventDate(event.getEventDate());
        eventInfo.setStartTime(event.getStartTime());
        eventInfo.setEndTime(event.getEndTime());
        eventInfo.setVenueName(event.getVenue().getName());
        eventInfo.setVenueCity(event.getVenue().getCity());
        response.setEvent(eventInfo);

        BookingResponse.CustomerInfo customerInfo = new BookingResponse.CustomerInfo();
        customerInfo.setName(user.getFullName());
        customerInfo.setEmail(user.getEmail());
        response.setCustomer(customerInfo);

        List<BookingSeat> seats = bookingSeatRepository.findByBookingIdWithDetails(booking.getId());
        List<BookingResponse.BookingSeatInfo> seatInfos = seats.stream().map(bs -> {
            BookingResponse.BookingSeatInfo si = new BookingResponse.BookingSeatInfo();
            si.setSeatLabel(bs.getEventSeat().getSeat().getLabel());
            si.setCategoryName(bs.getEventSeat().getCategory().getName());
            si.setPricePaid(bs.getPricePaid());
            return si;
        }).collect(Collectors.toList());
        response.setSeats(seatInfos);

        return response;
    }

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
