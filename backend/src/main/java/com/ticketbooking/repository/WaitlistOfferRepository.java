package com.ticketbooking.repository;

import com.ticketbooking.entity.WaitlistOffer;
import com.ticketbooking.entity.OfferStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface WaitlistOfferRepository extends JpaRepository<WaitlistOffer, Long> {

    Optional<WaitlistOffer> findByToken(String token);

    @Query("SELECT wo FROM WaitlistOffer wo JOIN FETCH wo.waitlistEntry we JOIN FETCH wo.eventSeat es WHERE wo.token = :token")
    Optional<WaitlistOffer> findByTokenWithDetails(@Param("token") String token);

    @Query("SELECT wo FROM WaitlistOffer wo JOIN FETCH wo.waitlistEntry we JOIN FETCH wo.eventSeat es WHERE wo.status = 'PENDING' AND wo.expiresAt <= :now")
    List<WaitlistOffer> findExpiredOffers(@Param("now") LocalDateTime now);

    @Query("SELECT wo FROM WaitlistOffer wo WHERE wo.eventSeat.id = :eventSeatId AND wo.status = 'PENDING'")
    Optional<WaitlistOffer> findPendingByEventSeatId(@Param("eventSeatId") Long eventSeatId);

    @Query("SELECT wo FROM WaitlistOffer wo JOIN FETCH wo.eventSeat es JOIN FETCH es.seat WHERE wo.waitlistEntry.id = :entryId AND wo.status = 'PENDING'")
    Optional<WaitlistOffer> findPendingByWaitlistEntryId(@Param("entryId") Long entryId);
}
