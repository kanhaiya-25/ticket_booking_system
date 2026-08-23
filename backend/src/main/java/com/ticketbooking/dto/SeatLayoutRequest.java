package com.ticketbooking.dto;

import java.util.List;

public class SeatLayoutRequest {
    private Long venueId;
    private List<SeatRow> rows;

    public static class SeatRow {
        private String rowLabel;
        private Long categoryId;
        private int seatCount;

        public String getRowLabel() { return rowLabel; }
        public void setRowLabel(String rowLabel) { this.rowLabel = rowLabel; }
        public Long getCategoryId() { return categoryId; }
        public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
        public int getSeatCount() { return seatCount; }
        public void setSeatCount(int seatCount) { this.seatCount = seatCount; }
    }

    public Long getVenueId() { return venueId; }
    public void setVenueId(Long venueId) { this.venueId = venueId; }
    public List<SeatRow> getRows() { return rows; }
    public void setRows(List<SeatRow> rows) { this.rows = rows; }
}
