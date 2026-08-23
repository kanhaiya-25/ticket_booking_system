package com.ticketbooking.repository;

import com.ticketbooking.entity.SeatHold;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SeatHoldRepository extends JpaRepository<SeatHold, Long> {

    Optional<SeatHold> findByEventSeatId(Long eventSeatId);

    List<SeatHold> findByUserId(Long userId);

    @Query("SELECT sh FROM SeatHold sh WHERE sh.user.id = :userId AND sh.eventSeat.event.id = :eventId")
    List<SeatHold> findByUserIdAndEventId(@Param("userId") Long userId, @Param("eventId") Long eventId);

    @Query("SELECT sh FROM SeatHold sh JOIN FETCH sh.eventSeat WHERE sh.expiresAt <= :now")
    List<SeatHold> findExpiredHolds(@Param("now") LocalDateTime now);

    @Modifying
    @Query("DELETE FROM SeatHold sh WHERE sh.eventSeat.id IN :eventSeatIds")
    void deleteByEventSeatIds(@Param("eventSeatIds") List<Long> eventSeatIds);

    @Modifying
    @Query("DELETE FROM SeatHold sh WHERE sh.expiresAt <= :now")
    int deleteExpiredHolds(@Param("now") LocalDateTime now);
}
