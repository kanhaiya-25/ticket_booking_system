package com.ticketbooking.controller;

import com.ticketbooking.dto.*;
import com.ticketbooking.entity.*;
import com.ticketbooking.repository.UserRepository;
import com.ticketbooking.service.VenueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Admin platform management")
public class AdminController {

    private final VenueService venueService;
    private final UserRepository userRepository;

    public AdminController(VenueService venueService, UserRepository userRepository) {
        this.venueService = venueService;
        this.userRepository = userRepository;
    }

    // ========== Venues ==========

    @GetMapping("/venues")
    @Operation(summary = "Get all venues")
    public ResponseEntity<Map<String, Object>> getVenues() {
        List<VenueResponse> venues = venueService.getAllVenues();
        return ResponseEntity.ok(Map.of("success", true, "data", venues));
    }

    @GetMapping("/venues/{id}")
    @Operation(summary = "Get venue details")
    public ResponseEntity<Map<String, Object>> getVenue(@PathVariable Long id) {
        VenueResponse venue = venueService.getVenue(id);
        return ResponseEntity.ok(Map.of("success", true, "data", venue));
    }

    @PostMapping("/venues")
    @Operation(summary = "Create a new venue")
    public ResponseEntity<Map<String, Object>> createVenue(@Valid @RequestBody VenueRequest request) {
        VenueResponse venue = venueService.createVenue(request);
        return ResponseEntity.ok(Map.of("success", true, "data", venue));
    }

    @PutMapping("/venues/{id}")
    @Operation(summary = "Update a venue")
    public ResponseEntity<Map<String, Object>> updateVenue(
            @PathVariable Long id, @Valid @RequestBody VenueRequest request) {
        VenueResponse venue = venueService.updateVenue(id, request);
        return ResponseEntity.ok(Map.of("success", true, "data", venue));
    }

    @DeleteMapping("/venues/{id}")
    @Operation(summary = "Deactivate a venue")
    public ResponseEntity<Map<String, Object>> deleteVenue(@PathVariable Long id) {
        venueService.deleteVenue(id);
        return ResponseEntity.ok(Map.of("success", true, "message", "Venue deactivated"));
    }

    // ========== Seat Layout ==========

    @PostMapping("/venues/{id}/seats")
    @Operation(summary = "Configure seat layout for a venue")
    public ResponseEntity<Map<String, Object>> configureSeatLayout(
            @PathVariable Long id, @RequestBody SeatLayoutRequest request) {
        request.setVenueId(id);
        venueService.configureSeatLayout(id, request);
        return ResponseEntity.ok(Map.of("success", true, "message", "Seat layout configured"));
    }

    // ========== Categories ==========

    @GetMapping("/venues/{venueId}/categories")
    @Operation(summary = "Get seat categories for a venue")
    public ResponseEntity<Map<String, Object>> getCategories(@PathVariable Long venueId) {
        List<SeatCategory> categories = venueService.getCategoriesByVenue(venueId);
        var catResponses = categories.stream().map(c -> Map.of(
                "id", c.getId(),
                "name", c.getName(),
                "colorCode", c.getColorCode() != null ? c.getColorCode() : "",
                "sortOrder", c.getSortOrder()
        )).collect(Collectors.toList());
        return ResponseEntity.ok(Map.of("success", true, "data", catResponses));
    }

    @PostMapping("/venues/{venueId}/categories")
    @Operation(summary = "Create a seat category")
    public ResponseEntity<Map<String, Object>> createCategory(
            @PathVariable Long venueId,
            @RequestBody Map<String, Object> request) {
        String name = (String) request.get("name");
        String colorCode = (String) request.getOrDefault("colorCode", "#666666");
        int sortOrder = request.containsKey("sortOrder") ? ((Number) request.get("sortOrder")).intValue() : 0;
        SeatCategory cat = venueService.createCategory(venueId, name, colorCode, sortOrder);
        return ResponseEntity.ok(Map.of("success", true, "data",
                Map.of("id", cat.getId(), "name", cat.getName(), "colorCode", cat.getColorCode())));
    }

    // ========== Users ==========

    @GetMapping("/users")
    @Operation(summary = "Get all users")
    public ResponseEntity<Map<String, Object>> getUsers(
            @RequestParam(required = false) String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<User> users;
        if (role != null && !role.isEmpty()) {
            users = userRepository.findByRole(Role.valueOf(role.toUpperCase()),
                    PageRequest.of(page, size, Sort.by("createdAt").descending()));
        } else {
            users = userRepository.findAll(PageRequest.of(page, size, Sort.by("createdAt").descending()));
        }

        var userResponses = users.map(u -> Map.of(
                "id", (Object) u.getId(),
                "email", u.getEmail(),
                "firstName", u.getFirstName(),
                "lastName", u.getLastName(),
                "role", u.getRole().name(),
                "active", u.isActive(),
                "createdAt", u.getCreatedAt().toString()
        ));
        return ResponseEntity.ok(Map.of("success", true, "data", userResponses));
    }

    @PutMapping("/users/{id}/status")
    @Operation(summary = "Activate or deactivate a user")
    public ResponseEntity<Map<String, Object>> toggleUserStatus(
            @PathVariable Long id, @RequestBody Map<String, Boolean> request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new com.ticketbooking.exception.ApiException("User not found", "USER_NOT_FOUND", 404));
        user.setActive(request.getOrDefault("active", true));
        userRepository.save(user);
        return ResponseEntity.ok(Map.of("success", true, "message", "User status updated"));
    }
}
