package com.ticketbooking.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "waitlist_offers", indexes = {
    @Index(name = "idx_waitlist_offer_token", columnList = "token"),
    @Index(name = "idx_waitlist_offer_expires", columnList = "expires_at")
})
public class WaitlistOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "waitlist_entry_id", nullable = false)
    private WaitlistEntry waitlistEntry;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_seat_id", nullable = false)
    private EventSeat eventSeat;

    @Column(nullable = false, unique = true)
    private String token;

    @Column(name = "offered_at", nullable = false)
    private LocalDateTime offeredAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OfferStatus status = OfferStatus.PENDING;

    @PrePersist
    protected void onCreate() {
        this.offeredAt = LocalDateTime.now();
    }

    public WaitlistOffer() {}

    public WaitlistOffer(WaitlistEntry waitlistEntry, EventSeat eventSeat, String token, LocalDateTime expiresAt) {
        this.waitlistEntry = waitlistEntry;
        this.eventSeat = eventSeat;
        this.token = token;
        this.expiresAt = expiresAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public WaitlistEntry getWaitlistEntry() { return waitlistEntry; }
    public void setWaitlistEntry(WaitlistEntry waitlistEntry) { this.waitlistEntry = waitlistEntry; }

    public EventSeat getEventSeat() { return eventSeat; }
    public void setEventSeat(EventSeat eventSeat) { this.eventSeat = eventSeat; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public LocalDateTime getOfferedAt() { return offeredAt; }

    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }

    public OfferStatus getStatus() { return status; }
    public void setStatus(OfferStatus status) { this.status = status; }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiresAt);
    }
}
