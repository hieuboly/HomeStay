package com.homestay.booking;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Phát ra khi booking được tạo, xác nhận, hủy hoặc hết hạn. */
public record BookingStatusChanged(Long bookingId, BookingStatus status, boolean paid, String email,
                                   String customerName, String roomName, LocalDate checkInDate,
                                   LocalDate checkOutDate, BigDecimal totalPrice) {

    static BookingStatusChanged of(Booking booking) {
        return new BookingStatusChanged(booking.getId(), booking.getStatus(), booking.isPaid(),
            booking.getUser().getEmail(), booking.getCustomerName(),
            booking.getRoom().getHomestay().getName() + " - " + booking.getRoom().getTitle(),
            booking.getCheckInDate(), booking.getCheckOutDate(), booking.getTotalPrice());
    }
}
