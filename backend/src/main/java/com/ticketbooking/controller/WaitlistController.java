package com.ticketbooking.controller;

import com.ticketbooking.dto.WaitlistResponse;
import com.ticketbooking.entity.User;
import com.ticketbooking.service.WaitlistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@Tag(name = "Waitlist", description = "Waitlist management")
public class WaitlistController {

    private final WaitlistService waitlistService;

    public WaitlistController(WaitlistService waitlistService) {
        this.waitlistService = waitlistService;
    }

    @PostMapping("/events/{eventId}/waitlist")
    @Operation(summary = "Join waitlist for an event category")
    public ResponseEntity<Map<String, Object>> joinWaitlist(
            @PathVariable Long eventId,
            @RequestBody Map<String, Long> request,
            @AuthenticationPrincipal User user) {
        Long categoryId = request.get("categoryId");
        WaitlistResponse response = waitlistService.joinWaitlist(eventId, categoryId, user.getId());
        return ResponseEntity.ok(Map.of("success", true, "data", response));
    }

    @GetMapping("/waitlist/my-entries")
    @Operation(summary = "Get current user's waitlist entries")
    public ResponseEntity<Map<String, Object>> getMyWaitlistEntries(
            @AuthenticationPrincipal User user) {
        List<WaitlistResponse> entries = waitlistService.getUserWaitlistEntries(user.getId());
        return ResponseEntity.ok(Map.of("success", true, "data", entries));
    }

    @PostMapping("/waitlist/{entryId}/cancel")
    @Operation(summary = "Cancel a waitlist entry")
    public ResponseEntity<Map<String, Object>> cancelWaitlist(
            @PathVariable Long entryId,
            @AuthenticationPrincipal User user) {
        waitlistService.cancelWaitlist(entryId, user.getId());
        return ResponseEntity.ok(Map.of("success", true, "message", "Waitlist entry cancelled"));
    }

    @PostMapping("/waitlist/offers/{token}/accept")
    @Operation(summary = "Accept a waitlist offer and complete booking")
    public ResponseEntity<Map<String, Object>> acceptOffer(@PathVariable String token) {
        Map<String, Object> result = waitlistService.acceptOffer(token);
        return ResponseEntity.ok(result);
    }
}
