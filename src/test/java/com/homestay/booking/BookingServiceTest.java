package com.homestay.booking;

import com.homestay.BookingTestBase;
import com.homestay.room.RoomSearchRequest;
import com.homestay.room.HomestayResult;
import com.homestay.room.Room;
import com.homestay.shared.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookingServiceTest extends BookingTestBase {
    @Autowired BookingRepository bookings;

    @Test
    void rejectsOverlapButAllowsBackToBackStays() {
        book("alice", START, START.plusDays(3));

        assertThatThrownBy(() -> book("bob", START.plusDays(2), START.plusDays(4)))
            .isInstanceOf(BusinessException.class);
        assertThat(book("bob", START.plusDays(3), START.plusDays(4)).getId()).isNotNull();
    }

    @Test
    void cancellingReleasesTheRoom() {
        Booking booking = book("alice", START, START.plusDays(3));
        assertThat(searchTestCity()).isEmpty();

        bookingService.cancelByGuest(booking.getId(), "alice");

        assertThat(searchTestCity()).hasSize(1);
        assertThat(book("bob", START, START.plusDays(3)).getId()).isNotNull();
    }

    @Test
    void guestCannotCancelSomeoneElsesBooking() {
        Booking booking = book("alice", START, START.plusDays(1));

        assertThatThrownBy(() -> bookingService.cancelByGuest(booking.getId(), "bob"))
            .isInstanceOf(AccessDeniedException.class);
        assertThat(statusOf(booking)).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void guestCannotCancelOnCheckInDay() {
        Booking booking = book("alice", LocalDate.now(), LocalDate.now().plusDays(1));

        assertThatThrownBy(() -> bookingService.cancelByGuest(booking.getId(), "alice"))
            .isInstanceOf(BusinessException.class);
    }

    @Test
    void cancelledBookingCannotBeConfirmed() {
        Booking booking = book("alice", START, START.plusDays(1));
        bookingService.cancelByAdmin(booking.getId());

        assertThatThrownBy(() -> bookingService.confirm(booking.getId())).isInstanceOf(BusinessException.class);
    }

    @Test
    void onlyStalePendingBookingsExpire() {
        Booking stale = book("alice", START, START.plusDays(1));
        Booking confirmed = book("alice", START.plusDays(1), START.plusDays(2));
        bookingService.confirm(confirmed.getId());
        jdbc.update("update bookings set created_at = ?", LocalDateTime.now().minusHours(3));
        Booking fresh = book("alice", START.plusDays(2), START.plusDays(3));

        bookingService.expirePendingBookings();

        assertThat(statusOf(stale)).isEqualTo(BookingStatus.EXPIRED);
        assertThat(statusOf(confirmed)).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(statusOf(fresh)).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void concurrentBookingsOfDifferentRoomsRespectPendingLimit() throws Exception {
        int attempts = 6;
        List<Room> rooms = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            rooms.add(createRoom("100"));
        }
        CountDownLatch start = new CountDownLatch(1);
        int successes = 0;
        try (var pool = Executors.newFixedThreadPool(attempts)) {
            List<Future<Boolean>> results = new ArrayList<>();
            for (Room target : rooms) {
                results.add(pool.submit(() -> {
                    start.await();
                    try {
                        book(target, "alice", START, START.plusDays(1));
                        return true;
                    } catch (BusinessException ex) {
                        return false;
                    }
                }));
            }
            start.countDown();
            for (Future<Boolean> result : results) {
                if (result.get()) {
                    successes++;
                }
            }
        }
        assertThat(successes).isEqualTo(BookingPolicy.MAX_PENDING);

        // Đơn đã xác nhận không tính vào giới hạn; người khác không bị ảnh hưởng.
        bookingService.confirm(bookings.findAll().getFirst().getId());
        assertThat(book("alice", START, START.plusDays(1)).getId()).isNotNull();
        assertThat(book("bob", START.plusDays(1), START.plusDays(2)).getId()).isNotNull();
    }

    @Test
    void onlyOneOfManyConcurrentBookingsWins() throws Exception {
        int attempts = 8;
        CountDownLatch start = new CountDownLatch(1);
        Callable<Boolean> attempt = () -> {
            start.await();
            try {
                book("alice", START, START.plusDays(2));
                return true;
            } catch (BusinessException ex) {
                return false;
            }
        };
        int successes = 0;
        try (var pool = Executors.newFixedThreadPool(attempts)) {
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 0; i < attempts; i++) {
                results.add(pool.submit(attempt));
            }
            start.countDown();
            for (Future<Boolean> result : results) {
                if (result.get()) {
                    successes++;
                }
            }
        }
        assertThat(successes).isEqualTo(1);
        assertThat(bookings.count()).isEqualTo(1);
    }

    @Test
    void homestayStaysVisibleWhileAnotherRoomIsFree() {
        Room other = createRoom("200");
        book("alice", START, START.plusDays(1));

        List<HomestayResult> results = searchTestCity();

        assertThat(results).hasSize(1);
        assertThat(results.getFirst().rooms()).extracting(Room::getId).containsExactly(other.getId());
        assertThat(results.getFirst().lowestPrice()).isEqualByComparingTo("200");
    }

    private List<HomestayResult> searchTestCity() {
        RoomSearchRequest search = new RoomSearchRequest();
        search.setCity("testcity");
        search.setCheckInDate(START);
        search.setCheckOutDate(START.plusDays(1));
        return homestayService.search(search);
    }
}
