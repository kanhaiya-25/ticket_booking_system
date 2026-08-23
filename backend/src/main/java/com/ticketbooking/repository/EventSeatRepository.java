package com.ticketbooking.repository;

import com.ticketbooking.entity.EventSeat;
import com.ticketbooking.entity.SeatStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

@Repository
public interface EventSeatRepository extends JpaRepository<EventSeat, Long> {

    @Query("SELECT es FROM EventSeat es JOIN FETCH es.seat s JOIN FETCH s.category JOIN FETCH es.category WHERE es.event.id = :eventId ORDER BY s.rowLabel, s.colNumber")
    List<EventSeat> findByEventIdWithDetails(@Param("eventId") Long eventId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT es FROM EventSeat es WHERE es.id = :id")
    Optional<EventSeat> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT es FROM EventSeat es JOIN FETCH es.seat s JOIN FETCH es.category c JOIN FETCH es.event WHERE es.id IN :ids ORDER BY es.id ASC")
    List<EventSeat> findByIdsForUpdate(@Param("ids") List<Long> ids);

    @Query("SELECT es FROM EventSeat es WHERE es.event.id = :eventId AND es.category.id = :categoryId AND es.status = :status")
    List<EventSeat> findByEventIdAndCategoryIdAndStatus(
            @Param("eventId") Long eventId,
            @Param("categoryId") Long categoryId,
            @Param("status") SeatStatus status);

    @Query("SELECT COUNT(es) FROM EventSeat es WHERE es.event.id = :eventId AND es.status = :status")
    long countByEventIdAndStatus(@Param("eventId") Long eventId, @Param("status") SeatStatus status);

    @Query("SELECT COUNT(es) FROM EventSeat es WHERE es.event.id = :eventId AND es.category.id = :categoryId AND es.status = :status")
    long countByEventIdAndCategoryIdAndStatus(
            @Param("eventId") Long eventId,
            @Param("categoryId") Long categoryId,
            @Param("status") SeatStatus status);

    @Query("SELECT COUNT(es) FROM EventSeat es WHERE es.event.id = :eventId")
    long countByEventId(@Param("eventId") Long eventId);
}
