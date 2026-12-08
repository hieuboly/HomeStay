package com.homestay.booking;

import com.homestay.shared.BusinessException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookingPolicyTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 1, 10);
    private final BookingPolicy policy = new BookingPolicy();

    @Test
    void acceptsBookingStartingTodayWithMaximumGuests() {
        assertThatCode(() -> policy.validate(TODAY, 2, TODAY, TODAY.plusDays(BookingPolicy.MAX_NIGHTS), 2)).doesNotThrowAnyException();
    }

    @Test
    void rejectsInvalidBookings() {
        assertRejected(TODAY.minusDays(1), TODAY.plusDays(1), 1);
        assertRejected(null, TODAY.plusDays(1), 1);
        assertRejected(TODAY, TODAY, 1);
        assertRejected(TODAY, null, 1);
        assertRejected(TODAY, TODAY.plusDays(BookingPolicy.MAX_NIGHTS + 1), 1);
        assertRejected(TODAY, TODAY.plusDays(1), 0);
        assertRejected(TODAY, TODAY.plusDays(1), 3);
    }

    @Test
    void chargesPerNight() {
        assertThat(policy.calculatePrice(new BigDecimal("100"), TODAY, TODAY.plusDays(3))).isEqualByComparingTo("300");
    }

    private void assertRejected(LocalDate checkIn, LocalDate checkOut, int guests) {
        assertThatThrownBy(() -> policy.validate(TODAY, 2, checkIn, checkOut, guests))
            .isInstanceOf(BusinessException.class);
    }
}
