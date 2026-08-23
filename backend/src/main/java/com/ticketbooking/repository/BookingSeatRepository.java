package com.ticketbooking.repository;

import com.ticketbooking.entity.BookingSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface BookingSeatRepository extends JpaRepository<BookingSeat, Long> {

    @Query("SELECT bs FROM BookingSeat bs JOIN FETCH bs.eventSeat es JOIN FETCH es.seat s JOIN FETCH es.category WHERE bs.booking.id = :bookingId")
    List<BookingSeat> findByBookingIdWithDetails(@Param("bookingId") Long bookingId);

    List<BookingSeat> findByBookingId(Long bookingId);
}
