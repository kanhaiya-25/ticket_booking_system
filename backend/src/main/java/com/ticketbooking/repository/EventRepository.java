package com.ticketbooking.repository;

import com.ticketbooking.entity.Event;
import com.ticketbooking.entity.EventStatus;
import com.ticketbooking.entity.EventType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    @Query("SELECT e FROM Event e JOIN FETCH e.venue JOIN FETCH e.organiser WHERE e.id = :id")
    Optional<Event> findByIdWithDetails(@Param("id") Long id);

    Page<Event> findByStatus(EventStatus status, Pageable pageable);

    Page<Event> findByOrganiserId(Long organiserId, Pageable pageable);

    @Query("SELECT e FROM Event e WHERE e.status = :status " +
           "AND (CAST(:search AS string) IS NULL OR LOWER(e.title) LIKE CONCAT('%', LOWER(CAST(:search AS string)), '%')) " +
           "AND (:eventType IS NULL OR e.eventType = :eventType) " +
           "AND (CAST(:city AS string) IS NULL OR LOWER(e.venue.city) LIKE CONCAT('%', LOWER(CAST(:city AS string)), '%')) " +
           "AND (:fromDate IS NULL OR e.eventDate >= :fromDate) " +
           "AND (:toDate IS NULL OR e.eventDate <= :toDate)")
    Page<Event> searchEvents(
            @Param("status") EventStatus status,
            @Param("search") String search,
            @Param("eventType") EventType eventType,
            @Param("city") String city,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            Pageable pageable);
}
