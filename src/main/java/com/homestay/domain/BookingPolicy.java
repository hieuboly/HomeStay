package com.homestay.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Booking rules isolated from HTTP, Spring, and persistence concerns. */
public class BookingPolicy {
    public BigDecimal calculatePrice(BigDecimal pricePerNight, Integer maxGuests,
                                     LocalDate checkInDate, LocalDate checkOutDate, Integer guestCount) {
        if (checkInDate == null || checkOutDate == null || checkInDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Ngày nhận phòng không hợp lệ.");
        }
        long nights = ChronoUnit.DAYS.between(checkInDate, checkOutDate);
        if (nights <= 0) {
            throw new IllegalArgumentException("Ngày trả phòng phải sau ngày nhận phòng.");
        }
        if (guestCount == null || guestCount < 1 || guestCount > maxGuests) {
            throw new IllegalArgumentException("Số khách phải từ 1 đến " + maxGuests + ".");
        }
        return pricePerNight.multiply(BigDecimal.valueOf(nights));
    }
}
