package com.ticketbooking.repository;

import com.ticketbooking.entity.Seat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SeatRepository extends JpaRepository<Seat, Long> {
    List<Seat> findByVenueIdAndActiveTrue(Long venueId);

    @Query("SELECT s FROM Seat s JOIN FETCH s.category WHERE s.venue.id = :venueId AND s.active = true ORDER BY s.rowLabel, s.colNumber")
    List<Seat> findByVenueIdWithCategory(@Param("venueId") Long venueId);

    List<Seat> findByVenueId(Long venueId);
}
