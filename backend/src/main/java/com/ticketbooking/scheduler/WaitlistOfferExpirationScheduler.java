package com.ticketbooking.scheduler;

import com.ticketbooking.entity.*;
import com.ticketbooking.repository.*;
import com.ticketbooking.service.WaitlistService;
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
 * Periodically expires waitlist offers that haven't been accepted.
 * When an offer expires:
 * 1. Mark offer EXPIRED
 * 2. Mark waitlist entry EXPIRED
 * 3. Release seat (OFFERED → AVAILABLE)
 * 4. Try to offer to next waitlisted customer
 *
 * Idempotent: re-checks state after locking to handle concurrent acceptance.
 */
@Component
public class WaitlistOfferExpirationScheduler {

    private static final Logger logger = LoggerFactory.getLogger(WaitlistOfferExpirationScheduler.class);

    private final WaitlistOfferRepository offerRepository;
    private final WaitlistEntryRepository entryRepository;
    private final EventSeatRepository eventSeatRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final WaitlistService waitlistService;

    public WaitlistOfferExpirationScheduler(WaitlistOfferRepository offerRepository,
                                             WaitlistEntryRepository entryRepository,
                                             EventSeatRepository eventSeatRepository,
                                             SimpMessagingTemplate messagingTemplate,
                                             WaitlistService waitlistService) {
        this.offerRepository = offerRepository;
        this.entryRepository = entryRepository;
        this.eventSeatRepository = eventSeatRepository;
        this.messagingTemplate = messagingTemplate;
        this.waitlistService = waitlistService;
    }

    @Scheduled(fixedRate = 30000)
    @Transactional
    public void expireWaitlistOffers() {
        LocalDateTime now = LocalDateTime.now();
        List<WaitlistOffer> expiredOffers = offerRepository.findExpiredOffers(now);

        if (expiredOffers.isEmpty()) {
            return;
        }

        logger.info("Processing {} expired waitlist offers", expiredOffers.size());

        for (WaitlistOffer offer : expiredOffers) {
            // Lock the seat to prevent race with concurrent acceptance
            EventSeat eventSeat = eventSeatRepository.findByIdForUpdate(offer.getEventSeat().getId())
                    .orElse(null);

            if (eventSeat == null) {
                offer.setStatus(OfferStatus.EXPIRED);
                offerRepository.save(offer);
                continue;
            }

            // Re-check: was the offer accepted between scan and lock?
            if (offer.getStatus() != OfferStatus.PENDING) {
                continue; // Already handled
            }

            // Expire the offer
            offer.setStatus(OfferStatus.EXPIRED);
            offerRepository.save(offer);

            // Update waitlist entry
            WaitlistEntry entry = offer.getWaitlistEntry();
            entry.setStatus(WaitlistStatus.EXPIRED);
            entryRepository.save(entry);

            // Only release if seat is still OFFERED (not already BOOKED)
            if (eventSeat.getStatus() == SeatStatus.OFFERED) {
                eventSeat.setStatus(SeatStatus.AVAILABLE);
                eventSeatRepository.save(eventSeat);

                logger.info("Waitlist offer expired: user={} seat={}. Checking next in queue...",
                        entry.getUser().getId(), eventSeat.getSeat().getLabel());

                // Try to offer to the next customer in the waitlist
                waitlistService.processWaitlistForSeat(eventSeat);
            }
        }
    }
}
