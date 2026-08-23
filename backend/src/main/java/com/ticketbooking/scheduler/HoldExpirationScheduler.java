package com.ticketbooking.scheduler;

import com.ticketbooking.entity.*;
import com.ticketbooking.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Periodically releases expired seat holds.
 * Only processes HELD seats (not OFFERED — those are managed by WaitlistOfferExpirationScheduler).
 * 
 * Idempotent: Running twice on the same expired holds produces the same result.
 * Re-checks state after obtaining lock to handle concurrent booking confirmations.
 */
@Component
public class HoldExpirationScheduler {

    private static final Logger logger = LoggerFactory.getLogger(HoldExpirationScheduler.class);

    private final SeatHoldRepository seatHoldRepository;
    private final EventSeatRepository eventSeatRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public HoldExpirationScheduler(SeatHoldRepository seatHoldRepository,
                                    EventSeatRepository eventSeatRepository,
                                    SimpMessagingTemplate messagingTemplate) {
        this.seatHoldRepository = seatHoldRepository;
        this.eventSeatRepository = eventSeatRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Scheduled(fixedRate = 30000)
    @Transactional
    public void releaseExpiredHolds() {
        LocalDateTime now = LocalDateTime.now();
        List<SeatHold> expiredHolds = seatHoldRepository.findExpiredHolds(now);

        if (expiredHolds.isEmpty()) {
            return;
        }

        logger.info("Processing {} expired seat holds", expiredHolds.size());

        for (SeatHold hold : expiredHolds) {
            // Lock the event seat to prevent race with concurrent booking
            EventSeat eventSeat = eventSeatRepository.findByIdForUpdate(hold.getEventSeat().getId())
                    .orElse(null);

            if (eventSeat == null) {
                seatHoldRepository.delete(hold);
                continue;
            }

            // Re-check: only release if still HELD (not already BOOKED by a just-completed booking)
            if (eventSeat.getStatus() == SeatStatus.HELD) {
                eventSeat.setStatus(SeatStatus.AVAILABLE);
                eventSeatRepository.save(eventSeat);

                // Broadcast update
                Map<String, Object> update = new HashMap<>();
                update.put("eventSeatId", eventSeat.getId());
                update.put("seatLabel", eventSeat.getSeat().getLabel());
                update.put("status", "AVAILABLE");
                update.put("timestamp", System.currentTimeMillis());
                messagingTemplate.convertAndSend(
                        "/topic/events/" + eventSeat.getEvent().getId() + "/seats", update);

                logger.debug("Released expired hold on seat {} for event {}",
                        eventSeat.getSeat().getLabel(), eventSeat.getEvent().getId());
            }
            // else: seat was BOOKED between scan and lock — just remove the hold record

            seatHoldRepository.delete(hold);
        }
    }
}
