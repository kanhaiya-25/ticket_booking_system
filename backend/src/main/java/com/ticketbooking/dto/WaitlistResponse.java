package com.ticketbooking.dto;

import java.time.LocalDateTime;

public class WaitlistResponse {
    private Long id;
    private Long eventId;
    private String eventTitle;
    private Long categoryId;
    private String categoryName;
    private String status;
    private long position;
    private LocalDateTime createdAt;
    private OfferInfo offer;

    public static class OfferInfo {
        private String token;
        private String seatLabel;
        private LocalDateTime expiresAt;
        private String status;

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public String getSeatLabel() { return seatLabel; }
        public void setSeatLabel(String seatLabel) { this.seatLabel = seatLabel; }
        public LocalDateTime getExpiresAt() { return expiresAt; }
        public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }
    public String getEventTitle() { return eventTitle; }
    public void setEventTitle(String eventTitle) { this.eventTitle = eventTitle; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public long getPosition() { return position; }
    public void setPosition(long position) { this.position = position; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public OfferInfo getOffer() { return offer; }
    public void setOffer(OfferInfo offer) { this.offer = offer; }
}
