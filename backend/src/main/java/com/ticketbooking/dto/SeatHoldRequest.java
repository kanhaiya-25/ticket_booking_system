package com.ticketbooking.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public class SeatHoldRequest {
    @NotNull(message = "Event ID is required")
    private Long eventId;

    @NotEmpty(message = "At least one seat must be selected")
    private List<Long> eventSeatIds;

    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }
    public List<Long> getEventSeatIds() { return eventSeatIds; }
    public void setEventSeatIds(List<Long> eventSeatIds) { this.eventSeatIds = eventSeatIds; }
}
