package com.homestay.booking;

import java.util.Set;

public enum BookingStatus {
    PENDING("Chờ xác nhận"),
    CONFIRMED("Đã xác nhận"),
    CANCELLED("Đã hủy"),
    EXPIRED("Hết hạn");

    /** Các trạng thái đang giữ phòng. */
    public static final Set<BookingStatus> OCCUPYING = Set.of(PENDING, CONFIRMED);

    private final String label;

    BookingStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isOccupying() {
        return OCCUPYING.contains(this);
    }
}
