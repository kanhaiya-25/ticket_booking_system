package com.ticketbooking.dto;

import java.time.LocalDateTime;
import java.util.List;

public class SeatHoldResponse {
    private boolean success;
    private String message;
    private Long eventId;
    private List<Long> heldSeatIds;
    private LocalDateTime expiresAt;
    private long remainingSeconds;

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }
    public List<Long> getHeldSeatIds() { return heldSeatIds; }
    public void setHeldSeatIds(List<Long> heldSeatIds) { this.heldSeatIds = heldSeatIds; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public long getRemainingSeconds() { return remainingSeconds; }
    public void setRemainingSeconds(long remainingSeconds) { this.remainingSeconds = remainingSeconds; }
}
