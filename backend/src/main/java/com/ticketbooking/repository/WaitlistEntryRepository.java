package com.ticketbooking.repository;

import com.ticketbooking.entity.WaitlistEntry;
import com.ticketbooking.entity.WaitlistStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

@Repository
public interface WaitlistEntryRepository extends JpaRepository<WaitlistEntry, Long> {

    @Query("SELECT we FROM WaitlistEntry we WHERE we.event.id = :eventId AND we.category.id = :categoryId AND we.status = 'WAITING' ORDER BY we.createdAt ASC")
    List<WaitlistEntry> findWaitingByEventAndCategory(
            @Param("eventId") Long eventId,
            @Param("categoryId") Long categoryId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT we FROM WaitlistEntry we WHERE we.event.id = :eventId AND we.category.id = :categoryId AND we.status = 'WAITING' ORDER BY we.createdAt ASC")
    List<WaitlistEntry> findWaitingByEventAndCategoryForUpdate(
            @Param("eventId") Long eventId,
            @Param("categoryId") Long categoryId);

    @Query("SELECT we FROM WaitlistEntry we WHERE we.user.id = :userId AND we.event.id = :eventId AND we.category.id = :categoryId AND we.status = 'WAITING'")
    Optional<WaitlistEntry> findActiveByUserAndEventAndCategory(
            @Param("userId") Long userId,
            @Param("eventId") Long eventId,
            @Param("categoryId") Long categoryId);

    @Query("SELECT we FROM WaitlistEntry we JOIN FETCH we.category WHERE we.user.id = :userId ORDER BY we.createdAt DESC")
    List<WaitlistEntry> findByUserIdWithDetails(@Param("userId") Long userId);

    @Query("SELECT COUNT(we) FROM WaitlistEntry we WHERE we.event.id = :eventId AND we.category.id = :categoryId AND we.status = 'WAITING' AND we.createdAt < (SELECT w.createdAt FROM WaitlistEntry w WHERE w.id = :entryId)")
    long getPositionInQueue(@Param("eventId") Long eventId, @Param("categoryId") Long categoryId, @Param("entryId") Long entryId);
}
