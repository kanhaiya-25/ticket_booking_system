package com.ticketbooking.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public class BookingResponse {
    private Long id;
    private String reference;
    private String status;
    private BigDecimal totalAmount;
    private String qrCodeData;
    private LocalDateTime createdAt;
    private LocalDateTime cancelledAt;
    private EventInfo event;
    private CustomerInfo customer;
    private List<BookingSeatInfo> seats;

    public static class EventInfo {
        private Long id;
        private String title;
        private String eventType;
        private LocalDate eventDate;
        private LocalTime startTime;
        private LocalTime endTime;
        private String venueName;
        private String venueCity;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getEventType() { return eventType; }
        public void setEventType(String eventType) { this.eventType = eventType; }
        public LocalDate getEventDate() { return eventDate; }
        public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
        public LocalTime getStartTime() { return startTime; }
        public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
        public LocalTime getEndTime() { return endTime; }
        public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
        public String getVenueName() { return venueName; }
        public void setVenueName(String venueName) { this.venueName = venueName; }
        public String getVenueCity() { return venueCity; }
        public void setVenueCity(String venueCity) { this.venueCity = venueCity; }
    }

    public static class CustomerInfo {
        private String name;
        private String email;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
    }

    public static class BookingSeatInfo {
        private String seatLabel;
        private String categoryName;
        private BigDecimal pricePaid;

        public String getSeatLabel() { return seatLabel; }
        public void setSeatLabel(String seatLabel) { this.seatLabel = seatLabel; }
        public String getCategoryName() { return categoryName; }
        public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
        public BigDecimal getPricePaid() { return pricePaid; }
        public void setPricePaid(BigDecimal pricePaid) { this.pricePaid = pricePaid; }
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public String getQrCodeData() { return qrCodeData; }
    public void setQrCodeData(String qrCodeData) { this.qrCodeData = qrCodeData; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }
    public EventInfo getEvent() { return event; }
    public void setEvent(EventInfo event) { this.event = event; }
    public CustomerInfo getCustomer() { return customer; }
    public void setCustomer(CustomerInfo customer) { this.customer = customer; }
    public List<BookingSeatInfo> getSeats() { return seats; }
    public void setSeats(List<BookingSeatInfo> seats) { this.seats = seats; }
}
