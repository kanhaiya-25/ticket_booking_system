package com.ticketbooking.dto;

public class VenueResponse {
    private Long id;
    private String name;
    private String address;
    private String city;
    private int totalCapacity;
    private boolean active;

    public VenueResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public int getTotalCapacity() { return totalCapacity; }
    public void setTotalCapacity(int totalCapacity) { this.totalCapacity = totalCapacity; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
