package com.ticketbooking.controller;

import com.ticketbooking.dto.*;
import com.ticketbooking.entity.User;
import com.ticketbooking.service.EventService;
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

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/events")
@Tag(name = "Events", description = "Event management")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    @Operation(summary = "Search and filter events")
    public ResponseEntity<Map<String, Object>> searchEvents(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        Page<EventResponse> events = eventService.searchEvents(
                search, eventType, city, fromDate, toDate,
                PageRequest.of(page, size, Sort.by("eventDate").ascending()));
        return ResponseEntity.ok(Map.of("success", true, "data", events));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get event details")
    public ResponseEntity<Map<String, Object>> getEvent(@PathVariable Long id) {
        EventResponse event = eventService.getEvent(id);
        return ResponseEntity.ok(Map.of("success", true, "data", event));
    }

    @GetMapping("/{id}/seats")
    @Operation(summary = "Get event seat map")
    public ResponseEntity<Map<String, Object>> getEventSeats(@PathVariable Long id) {
        List<EventSeatResponse> seats = eventService.getEventSeats(id);
        return ResponseEntity.ok(Map.of("success", true, "data", seats));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ORGANISER', 'ADMIN')")
    @Operation(summary = "Create a new event")
    public ResponseEntity<Map<String, Object>> createEvent(
            @Valid @RequestBody EventRequest request,
            @AuthenticationPrincipal User user) {
        EventResponse event = eventService.createEvent(request, user.getId());
        return ResponseEntity.ok(Map.of("success", true, "data", event));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ORGANISER', 'ADMIN')")
    @Operation(summary = "Update an event")
    public ResponseEntity<Map<String, Object>> updateEvent(
            @PathVariable Long id,
            @Valid @RequestBody EventRequest request,
            @AuthenticationPrincipal User user) {
        EventResponse event = eventService.updateEvent(id, request, user.getId());
        return ResponseEntity.ok(Map.of("success", true, "data", event));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ORGANISER', 'ADMIN')")
    @Operation(summary = "Cancel an event")
    public ResponseEntity<Map<String, Object>> cancelEvent(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {
        eventService.cancelEvent(id, user.getId());
        return ResponseEntity.ok(Map.of("success", true, "message", "Event cancelled"));
    }

    @GetMapping("/organiser/my-events")
    @PreAuthorize("hasAnyRole('ORGANISER', 'ADMIN')")
    @Operation(summary = "Get organiser's events")
    public ResponseEntity<Map<String, Object>> getMyEvents(
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<EventResponse> events = eventService.getOrganiserEvents(user.getId(),
                PageRequest.of(page, size, Sort.by("eventDate").descending()));
        return ResponseEntity.ok(Map.of("success", true, "data", events));
    }

    @GetMapping("/{id}/stats")
    @PreAuthorize("hasAnyRole('ORGANISER', 'ADMIN')")
    @Operation(summary = "Get event statistics")
    public ResponseEntity<Map<String, Object>> getEventStats(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {
        Map<String, Object> stats = eventService.getEventStats(id, user.getId());
        return ResponseEntity.ok(Map.of("success", true, "data", stats));
    }
}
