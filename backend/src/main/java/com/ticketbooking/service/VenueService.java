package com.ticketbooking.service;

import com.ticketbooking.dto.*;
import com.ticketbooking.entity.*;
import com.ticketbooking.exception.ApiException;
import com.ticketbooking.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class VenueService {

    private final VenueRepository venueRepository;
    private final SeatRepository seatRepository;
    private final SeatCategoryRepository categoryRepository;

    public VenueService(VenueRepository venueRepository, SeatRepository seatRepository,
                        SeatCategoryRepository categoryRepository) {
        this.venueRepository = venueRepository;
        this.seatRepository = seatRepository;
        this.categoryRepository = categoryRepository;
    }

    public List<VenueResponse> getAllVenues() {
        return venueRepository.findByActiveTrue().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public VenueResponse getVenue(Long id) {
        Venue venue = venueRepository.findById(id)
                .orElseThrow(() -> new ApiException("Venue not found", "VENUE_NOT_FOUND", 404));
        return toResponse(venue);
    }

    @Transactional
    public VenueResponse createVenue(VenueRequest request) {
        Venue venue = new Venue(request.getName(), request.getAddress(), request.getCity());
        venue = venueRepository.save(venue);
        return toResponse(venue);
    }

    @Transactional
    public VenueResponse updateVenue(Long id, VenueRequest request) {
        Venue venue = venueRepository.findById(id)
                .orElseThrow(() -> new ApiException("Venue not found", "VENUE_NOT_FOUND", 404));
        venue.setName(request.getName());
        venue.setAddress(request.getAddress());
        venue.setCity(request.getCity());
        venue = venueRepository.save(venue);
        return toResponse(venue);
    }

    @Transactional
    public void deleteVenue(Long id) {
        Venue venue = venueRepository.findById(id)
                .orElseThrow(() -> new ApiException("Venue not found", "VENUE_NOT_FOUND", 404));
        venue.setActive(false);
        venueRepository.save(venue);
    }

    @Transactional
    public void configureSeatLayout(Long venueId, SeatLayoutRequest request) {
        Venue venue = venueRepository.findById(venueId)
                .orElseThrow(() -> new ApiException("Venue not found", "VENUE_NOT_FOUND", 404));

        // Remove existing seats
        List<Seat> existingSeats = seatRepository.findByVenueId(venueId);
        seatRepository.deleteAll(existingSeats);

        int totalCapacity = 0;
        int rowIdx = 0;

        for (SeatLayoutRequest.SeatRow row : request.getRows()) {
            SeatCategory category = categoryRepository.findById(row.getCategoryId())
                    .orElseThrow(() -> new ApiException("Category not found", "CATEGORY_NOT_FOUND", 404));

            for (int col = 1; col <= row.getSeatCount(); col++) {
                Seat seat = new Seat(venue, category, row.getRowLabel(), col,
                        row.getRowLabel() + col);
                seat.setPositionX(col - 1);
                seat.setPositionY(rowIdx);
                seatRepository.save(seat);
                totalCapacity++;
            }
            rowIdx++;
        }

        venue.setTotalCapacity(totalCapacity);
        venueRepository.save(venue);
    }

    public List<SeatCategory> getCategoriesByVenue(Long venueId) {
        return categoryRepository.findByVenueIdOrderBySortOrder(venueId);
    }

    @Transactional
    public SeatCategory createCategory(Long venueId, String name, String colorCode, int sortOrder) {
        Venue venue = venueRepository.findById(venueId)
                .orElseThrow(() -> new ApiException("Venue not found", "VENUE_NOT_FOUND", 404));
        SeatCategory category = new SeatCategory(venue, name, colorCode, sortOrder);
        return categoryRepository.save(category);
    }

    private VenueResponse toResponse(Venue venue) {
        VenueResponse response = new VenueResponse();
        response.setId(venue.getId());
        response.setName(venue.getName());
        response.setAddress(venue.getAddress());
        response.setCity(venue.getCity());
        response.setTotalCapacity(venue.getTotalCapacity());
        response.setActive(venue.isActive());
        return response;
    }
}
