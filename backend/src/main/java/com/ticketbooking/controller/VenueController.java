package com.ticketbooking.controller;

import com.ticketbooking.dto.VenueResponse;
import com.ticketbooking.entity.SeatCategory;
import com.ticketbooking.service.VenueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/venues")
@Tag(name = "Venues", description = "Public & Organiser venue information")
public class VenueController {

    private final VenueService venueService;

    public VenueController(VenueService venueService) {
        this.venueService = venueService;
    }

    @GetMapping
    @Operation(summary = "Get all active venues")
    public ResponseEntity<Map<String, Object>> getAllVenues() {
        List<VenueResponse> venues = venueService.getAllVenues();
        return ResponseEntity.ok(Map.of("success", true, "data", venues));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get venue by ID")
    public ResponseEntity<Map<String, Object>> getVenue(@PathVariable Long id) {
        VenueResponse venue = venueService.getVenue(id);
        return ResponseEntity.ok(Map.of("success", true, "data", venue));
    }

    @GetMapping("/{id}/categories")
    @Operation(summary = "Get seat categories for a venue")
    public ResponseEntity<Map<String, Object>> getVenueCategories(@PathVariable Long id) {
        List<SeatCategory> categories = venueService.getCategoriesByVenue(id);
        var response = categories.stream().map(c -> Map.of(
                "id", c.getId(),
                "name", c.getName(),
                "colorCode", c.getColorCode() != null ? c.getColorCode() : "#6366f1",
                "sortOrder", c.getSortOrder()
        )).collect(Collectors.toList());
        return ResponseEntity.ok(Map.of("success", true, "data", response));
    }
}
