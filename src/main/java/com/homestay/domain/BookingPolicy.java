package com.homestay.domain;

import com.homestay.exception.BusinessException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Booking rules isolated from HTTP, Spring, and persistence concerns. */
public class BookingPolicy {

    public void validate(LocalDate today, Integer maxGuests,
                         LocalDate checkInDate, LocalDate checkOutDate, Integer guestCount) {
        if (checkInDate == null || checkInDate.isBefore(today)) {
            throw new BusinessException("Ngày nhận phòng không hợp lệ.");
        }
        if (checkOutDate == null || !checkOutDate.isAfter(checkInDate)) {
            throw new BusinessException("Ngày trả phòng phải sau ngày nhận phòng.");
        }
        if (guestCount == null || guestCount < 1 || guestCount > maxGuests) {
            throw new BusinessException("Số khách phải từ 1 đến " + maxGuests + ".");
        }
    }

    public BigDecimal calculatePrice(BigDecimal pricePerNight, LocalDate checkInDate, LocalDate checkOutDate) {
        return pricePerNight.multiply(BigDecimal.valueOf(ChronoUnit.DAYS.between(checkInDate, checkOutDate)));
    }
}
