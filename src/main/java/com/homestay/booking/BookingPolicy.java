package com.homestay.booking;

import com.homestay.shared.BusinessException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Booking rules isolated from HTTP, Spring, and persistence concerns. */
class BookingPolicy {
    static final int MAX_NIGHTS = 30;
    static final int MAX_PENDING = 3;

    public void validate(LocalDate today, Integer maxGuests,
                         LocalDate checkInDate, LocalDate checkOutDate, Integer guestCount) {
        if (checkInDate == null || checkInDate.isBefore(today)) {
            throw new BusinessException("Ngày nhận phòng không hợp lệ.");
        }
        if (checkOutDate == null || !checkOutDate.isAfter(checkInDate)) {
            throw new BusinessException("Ngày trả phòng phải sau ngày nhận phòng.");
        }
        if (checkOutDate.isAfter(checkInDate.plusDays(MAX_NIGHTS))) {
            throw new BusinessException("Mỗi lượt chỉ được đặt tối đa " + MAX_NIGHTS + " đêm.");
        }
        if (guestCount == null || guestCount < 1 || guestCount > maxGuests) {
            throw new BusinessException("Số khách phải từ 1 đến " + maxGuests + ".");
        }
    }

    /** Không cho một người giữ nhiều phòng cùng lúc mà chưa trả tiền. */
    public void validatePendingCount(long pendingCount) {
        if (pendingCount >= MAX_PENDING) {
            throw new BusinessException("Bạn đang có " + pendingCount
                + " đặt phòng chờ xác nhận. Vui lòng thanh toán hoặc hủy bớt trước khi đặt thêm.");
        }
    }

    public BigDecimal calculatePrice(BigDecimal pricePerNight, LocalDate checkInDate, LocalDate checkOutDate) {
        return pricePerNight.multiply(BigDecimal.valueOf(ChronoUnit.DAYS.between(checkInDate, checkOutDate)));
    }
}
