package com.ticketbooking.service;

import com.ticketbooking.dto.*;
import com.ticketbooking.entity.*;
import com.ticketbooking.exception.ApiException;
import com.ticketbooking.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class EventService {

    private static final Logger logger = LoggerFactory.getLogger(EventService.class);

    private final EventRepository eventRepository;
    private final VenueRepository venueRepository;
    private final UserRepository userRepository;
    private final SeatRepository seatRepository;
    private final SeatCategoryRepository categoryRepository;
    private final EventSeatRepository eventSeatRepository;

    public EventService(EventRepository eventRepository, VenueRepository venueRepository,
                        UserRepository userRepository, SeatRepository seatRepository,
                        SeatCategoryRepository categoryRepository, EventSeatRepository eventSeatRepository) {
        this.eventRepository = eventRepository;
        this.venueRepository = venueRepository;
        this.userRepository = userRepository;
        this.seatRepository = seatRepository;
        this.categoryRepository = categoryRepository;
        this.eventSeatRepository = eventSeatRepository;
    }

    @Transactional
    public EventResponse createEvent(EventRequest request, Long organiserId) {
        User organiser = userRepository.findById(organiserId)
                .orElseThrow(() -> new ApiException("User not found", "USER_NOT_FOUND", 404));

        if (organiser.getRole() != Role.ORGANISER && organiser.getRole() != Role.ADMIN) {
            throw new ApiException("Only organisers can create events", "FORBIDDEN", 403);
        }

        Venue venue = venueRepository.findById(request.getVenueId())
                .orElseThrow(() -> new ApiException("Venue not found", "VENUE_NOT_FOUND", 404));

        Event event = new Event();
        event.setOrganiser(organiser);
        event.setVenue(venue);
        event.setTitle(request.getTitle());
        event.setDescription(request.getDescription());
        event.setEventType(EventType.valueOf(request.getEventType()));
        event.setPosterUrl(request.getPosterUrl());
        event.setEventDate(request.getEventDate());
        event.setStartTime(request.getStartTime());
        event.setEndTime(request.getEndTime());
        event.setStatus(EventStatus.PUBLISHED);

        event = eventRepository.save(event);

        // Generate event seats from venue seats
        generateEventSeats(event, venue, request.getCategoryPricing());

        logger.info("Created event '{}' (ID: {}) with seats from venue '{}'", event.getTitle(), event.getId(), venue.getName());

        return toResponse(event);
    }

    private void generateEventSeats(Event event, Venue venue, Map<Long, BigDecimal> categoryPricing) {
        List<Seat> venueSeats = seatRepository.findByVenueIdAndActiveTrue(venue.getId());

        for (Seat seat : venueSeats) {
            BigDecimal price = BigDecimal.ZERO;
            if (categoryPricing != null && categoryPricing.containsKey(seat.getCategory().getId())) {
                price = categoryPricing.get(seat.getCategory().getId());
            }

            EventSeat eventSeat = new EventSeat(event, seat, seat.getCategory(), price);
            eventSeatRepository.save(eventSeat);
        }
    }

    @Transactional
    public EventResponse updateEvent(Long eventId, EventRequest request, Long organiserId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ApiException("Event not found", "EVENT_NOT_FOUND", 404));

        if (!event.getOrganiser().getId().equals(organiserId)) {
            throw new ApiException("You can only manage your own events", "FORBIDDEN", 403);
        }

        if (event.getStatus() == EventStatus.CANCELLED) {
            throw new ApiException("Cannot edit a cancelled event", "EVENT_CANCELLED", 400);
        }

        event.setTitle(request.getTitle());
        event.setDescription(request.getDescription());
        event.setEventType(EventType.valueOf(request.getEventType()));
        event.setPosterUrl(request.getPosterUrl());
        event.setEventDate(request.getEventDate());
        event.setStartTime(request.getStartTime());
        event.setEndTime(request.getEndTime());

        event = eventRepository.save(event);
        return toResponse(event);
    }

    @Transactional
    public void cancelEvent(Long eventId, Long organiserId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ApiException("Event not found", "EVENT_NOT_FOUND", 404));

        if (!event.getOrganiser().getId().equals(organiserId)) {
            throw new ApiException("You can only manage your own events", "FORBIDDEN", 403);
        }

        event.setStatus(EventStatus.CANCELLED);
        eventRepository.save(event);
    }

    public EventResponse getEvent(Long id) {
        Event event = eventRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ApiException("Event not found", "EVENT_NOT_FOUND", 404));
        return toResponse(event);
    }

    public Page<EventResponse> searchEvents(String search, String eventType, String city,
                                             String fromDate, String toDate, Pageable pageable) {
        if (search != null && search.trim().isEmpty()) {
            search = null;
        }
        if (city != null && city.trim().isEmpty()) {
            city = null;
        }
        EventType type = null;
        if (eventType != null && !eventType.trim().isEmpty()) {
            try { type = EventType.valueOf(eventType.trim().toUpperCase()); } catch (Exception ignored) {}
        }

        java.time.LocalDate from = null;
        if (fromDate != null && !fromDate.isEmpty()) {
            from = java.time.LocalDate.parse(fromDate);
        }

        java.time.LocalDate to = null;
        if (toDate != null && !toDate.isEmpty()) {
            to = java.time.LocalDate.parse(toDate);
        }

        return eventRepository.searchEvents(EventStatus.PUBLISHED, search, type, city, from, to, pageable)
                .map(this::toResponse);
    }

    public Page<EventResponse> getOrganiserEvents(Long organiserId, Pageable pageable) {
        return eventRepository.findByOrganiserId(organiserId, pageable)
                .map(this::toResponse);
    }

    public List<EventSeatResponse> getEventSeats(Long eventId) {
        List<EventSeat> seats = eventSeatRepository.findByEventIdWithDetails(eventId);
        return seats.stream().map(this::toSeatResponse).collect(Collectors.toList());
    }

    public Map<String, Object> getEventStats(Long eventId, Long organiserId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ApiException("Event not found", "EVENT_NOT_FOUND", 404));

        if (!event.getOrganiser().getId().equals(organiserId)) {
            throw new ApiException("You can only view stats for your own events", "FORBIDDEN", 403);
        }

        Map<String, Object> stats = new HashMap<>();
        long total = eventSeatRepository.countByEventId(eventId);
        long booked = eventSeatRepository.countByEventIdAndStatus(eventId, SeatStatus.BOOKED);
        long available = eventSeatRepository.countByEventIdAndStatus(eventId, SeatStatus.AVAILABLE);
        long held = eventSeatRepository.countByEventIdAndStatus(eventId, SeatStatus.HELD);

        stats.put("totalSeats", total);
        stats.put("bookedSeats", booked);
        stats.put("availableSeats", available);
        stats.put("heldSeats", held);
        stats.put("occupancyPercentage", total > 0 ? (double) booked / total * 100 : 0);




        // Category-wise breakdown
        List<SeatCategory> categories = categoryRepository.findByVenueIdOrderBySortOrder(event.getVenue().getId());
        List<Map<String, Object>> categoryStats = new ArrayList<>();
        for (SeatCategory cat : categories) {
            Map<String, Object> catStat = new HashMap<>();
            catStat.put("categoryId", cat.getId());
            catStat.put("categoryName", cat.getName());
            catStat.put("booked", eventSeatRepository.countByEventIdAndCategoryIdAndStatus(eventId, cat.getId(), SeatStatus.BOOKED));
            catStat.put("available", eventSeatRepository.countByEventIdAndCategoryIdAndStatus(eventId, cat.getId(), SeatStatus.AVAILABLE));
            catStat.put("total", eventSeatRepository.countByEventIdAndCategoryIdAndStatus(eventId, cat.getId(), SeatStatus.AVAILABLE)
                    + eventSeatRepository.countByEventIdAndCategoryIdAndStatus(eventId, cat.getId(), SeatStatus.BOOKED)
                    + eventSeatRepository.countByEventIdAndCategoryIdAndStatus(eventId, cat.getId(), SeatStatus.HELD)
                    + eventSeatRepository.countByEventIdAndCategoryIdAndStatus(eventId, cat.getId(), SeatStatus.BLOCKED));
            categoryStats.add(catStat);
        }
        stats.put("categories", categoryStats);

        return stats;
    }

    public EventResponse toResponse(Event event) {
        EventResponse response = new EventResponse();
        response.setId(event.getId());
        response.setTitle(event.getTitle());
        response.setDescription(event.getDescription());
        response.setEventType(event.getEventType().name());
        response.setPosterUrl(event.getPosterUrl());
        response.setEventDate(event.getEventDate());
        response.setStartTime(event.getStartTime());
        response.setEndTime(event.getEndTime());
        response.setStatus(event.getStatus().name());
        response.setCreatedAt(event.getCreatedAt());
        response.setOrganiserId(event.getOrganiser().getId());
        response.setOrganiserName(event.getOrganiser().getFullName());

        VenueResponse venueResponse = new VenueResponse();
        venueResponse.setId(event.getVenue().getId());
        venueResponse.setName(event.getVenue().getName());
        venueResponse.setAddress(event.getVenue().getAddress());
        venueResponse.setCity(event.getVenue().getCity());
        venueResponse.setTotalCapacity(event.getVenue().getTotalCapacity());
        response.setVenue(venueResponse);

        // Seat counts
        long total = eventSeatRepository.countByEventId(event.getId());
        long available = eventSeatRepository.countByEventIdAndStatus(event.getId(), SeatStatus.AVAILABLE);
        long booked = eventSeatRepository.countByEventIdAndStatus(event.getId(), SeatStatus.BOOKED);
        response.setTotalSeats(total);
        response.setAvailableSeats(available);
        response.setBookedSeats(booked);

        // Category info with pricing
        List<SeatCategory> categories = categoryRepository.findByVenueIdOrderBySortOrder(event.getVenue().getId());
        List<EventResponse.CategoryInfo> catInfos = new ArrayList<>();
        BigDecimal minPrice = null;
        BigDecimal maxPrice = null;

        for (SeatCategory cat : categories) {
            EventResponse.CategoryInfo info = new EventResponse.CategoryInfo();
            info.setId(cat.getId());
            info.setName(cat.getName());
            info.setColorCode(cat.getColorCode());

            // Get price from first event seat in this category
            List<EventSeat> catSeats = eventSeatRepository.findByEventIdAndCategoryIdAndStatus(
                    event.getId(), cat.getId(), SeatStatus.AVAILABLE);
            if (!catSeats.isEmpty()) {
                info.setPrice(catSeats.get(0).getPrice());
                if (minPrice == null || catSeats.get(0).getPrice().compareTo(minPrice) < 0) {
                    minPrice = catSeats.get(0).getPrice();
                }
                if (maxPrice == null || catSeats.get(0).getPrice().compareTo(maxPrice) > 0) {
                    maxPrice = catSeats.get(0).getPrice();
                }
            } else {
                // Check booked/held seats for price
                List<EventSeat> allCatSeats = eventSeatRepository.findByEventIdAndCategoryIdAndStatus(
                        event.getId(), cat.getId(), SeatStatus.BOOKED);
                if (!allCatSeats.isEmpty()) {
                    info.setPrice(allCatSeats.get(0).getPrice());
                }
            }

            long catAvailable = eventSeatRepository.countByEventIdAndCategoryIdAndStatus(event.getId(), cat.getId(), SeatStatus.AVAILABLE);
            long catTotal = eventSeatRepository.countByEventIdAndCategoryIdAndStatus(event.getId(), cat.getId(), SeatStatus.AVAILABLE)
                    + eventSeatRepository.countByEventIdAndCategoryIdAndStatus(event.getId(), cat.getId(), SeatStatus.BOOKED)
                    + eventSeatRepository.countByEventIdAndCategoryIdAndStatus(event.getId(), cat.getId(), SeatStatus.HELD)
                    + eventSeatRepository.countByEventIdAndCategoryIdAndStatus(event.getId(), cat.getId(), SeatStatus.BLOCKED);
            info.setAvailable(catAvailable);
            info.setTotal(catTotal);
            catInfos.add(info);
        }

        response.setCategories(catInfos);
        response.setMinPrice(minPrice);
        response.setMaxPrice(maxPrice);

        return response;
    }

    private EventSeatResponse toSeatResponse(EventSeat eventSeat) {
        EventSeatResponse response = new EventSeatResponse();
        response.setId(eventSeat.getId());
        response.setSeatId(eventSeat.getSeat().getId());
        response.setLabel(eventSeat.getSeat().getLabel());
        response.setRowLabel(eventSeat.getSeat().getRowLabel());
        response.setColNumber(eventSeat.getSeat().getColNumber());
        response.setPositionX(eventSeat.getSeat().getPositionX());
        response.setPositionY(eventSeat.getSeat().getPositionY());
        response.setCategoryName(eventSeat.getCategory().getName());
        response.setCategoryId(eventSeat.getCategory().getId());
        response.setCategoryColor(eventSeat.getCategory().getColorCode());
        response.setPrice(eventSeat.getPrice());
        response.setStatus(eventSeat.getStatus().name());
        return response;
    }
}
