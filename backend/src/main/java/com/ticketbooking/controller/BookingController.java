package com.ticketbooking.controller;

import com.ticketbooking.dto.*;
import com.ticketbooking.entity.User;
import com.ticketbooking.service.BookingService;
import com.ticketbooking.service.SeatHoldService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@Tag(name = "Bookings", description = "Seat holds and booking management")
public class BookingController {

    private final BookingService bookingService;
    private final SeatHoldService seatHoldService;

    public BookingController(BookingService bookingService, SeatHoldService seatHoldService) {
        this.bookingService = bookingService;
        this.seatHoldService = seatHoldService;
    }

    // ========== Seat Holds ==========

    @PostMapping("/events/{eventId}/holds")
    @Operation(summary = "Hold seats for checkout")
    public ResponseEntity<Map<String, Object>> holdSeats(
            @PathVariable Long eventId,
            @Valid @RequestBody SeatHoldRequest request,
            @AuthenticationPrincipal User user) {
        request.setEventId(eventId);
        SeatHoldResponse response = seatHoldService.holdSeats(request, user.getId());
        return ResponseEntity.ok(Map.of("success", true, "data", response));
    }

    @DeleteMapping("/events/{eventId}/holds")
    @Operation(summary = "Release held seats")
    public ResponseEntity<Map<String, Object>> releaseHolds(
            @PathVariable Long eventId,
            @AuthenticationPrincipal User user) {
        seatHoldService.releaseHolds(eventId, user.getId());
        return ResponseEntity.ok(Map.of("success", true, "message", "Seats released"));
    }

    // ========== Bookings ==========

    @PostMapping("/bookings")
    @Operation(summary = "Confirm booking from held seats")
    public ResponseEntity<Map<String, Object>> confirmBooking(
            @Valid @RequestBody BookingRequest request,
            @AuthenticationPrincipal User user) {
        BookingResponse response = bookingService.confirmBooking(request, user.getId());
        return ResponseEntity.ok(Map.of("success", true, "data", response));
    }

    @GetMapping("/bookings")
    @Operation(summary = "Get customer's booking history")
    public ResponseEntity<Map<String, Object>> getMyBookings(
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<BookingResponse> bookings = bookingService.getUserBookings(
                user.getId(), PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(Map.of("success", true, "data", bookings));
    }

    @GetMapping("/bookings/{id}")
    @Operation(summary = "Get booking details")
    public ResponseEntity<Map<String, Object>> getBooking(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {
        BookingResponse response = bookingService.getBooking(id, user.getId());
        return ResponseEntity.ok(Map.of("success", true, "data", response));
    }

    @PostMapping("/bookings/{id}/cancel")
    @Operation(summary = "Cancel a booking")
    public ResponseEntity<Map<String, Object>> cancelBooking(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {
        BookingResponse response = bookingService.cancelBooking(id, user.getId());
        return ResponseEntity.ok(Map.of("success", true, "data", response));
    }

    @GetMapping("/events/{eventId}/bookings")
    @PreAuthorize("hasAnyRole('ORGANISER', 'ADMIN')")
    @Operation(summary = "Get bookings for an event (organiser)")
    public ResponseEntity<Map<String, Object>> getEventBookings(
            @PathVariable Long eventId,
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<BookingResponse> bookings = bookingService.getEventBookings(
                eventId, user.getId(), PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(Map.of("success", true, "data", bookings));
    }
}
