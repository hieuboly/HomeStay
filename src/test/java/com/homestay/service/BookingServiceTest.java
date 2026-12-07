package com.homestay.service;

import com.homestay.domain.BookingStatus;
import com.homestay.domain.Role;
import com.homestay.dto.BookingRequest;
import com.homestay.dto.RoomSearchRequest;
import com.homestay.entity.Booking;
import com.homestay.entity.Room;
import com.homestay.entity.User;
import com.homestay.exception.BusinessException;
import com.homestay.repository.BookingRepository;
import com.homestay.repository.RoomRepository;
import com.homestay.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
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

@SpringBootTest
@ActiveProfiles("test")
class BookingServiceTest {
    private static final LocalDate START = LocalDate.now().plusDays(10);

    @Autowired BookingService bookingService;
    @Autowired RoomService roomService;
    @Autowired BookingRepository bookings;
    @Autowired RoomRepository rooms;
    @Autowired UserRepository users;
    @Autowired JdbcTemplate jdbc;

    private Room room;

    @BeforeEach
    void setUp() {
        cleanUp();
        room = rooms.save(Room.builder().title("Test").city("TestCity").pricePerNight(new BigDecimal("100"))
            .maxGuests(2).bedrooms(1).bathrooms(1).rating(5).imageUrl("x").build());
        for (String name : List.of("alice", "bob")) {
            users.save(User.builder().username(name).email(name + "@test.vn").password("x").role(Role.USER).build());
        }
    }

    @AfterEach
    void cleanUp() {
        bookings.deleteAll();
        jdbc.update("delete from rooms where city = 'TestCity'");
        users.deleteAll();
    }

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
        assertThat(status(booking)).isEqualTo(BookingStatus.PENDING);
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
        jdbc.update("update bookings set created_at = ?", LocalDateTime.now().minusHours(25));
        Booking fresh = book("alice", START.plusDays(2), START.plusDays(3));

        bookingService.expirePendingBookings();

        assertThat(status(stale)).isEqualTo(BookingStatus.EXPIRED);
        assertThat(status(confirmed)).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(status(fresh)).isEqualTo(BookingStatus.PENDING);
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

    private List<Room> searchTestCity() {
        RoomSearchRequest search = new RoomSearchRequest();
        search.setCity("testcity");
        search.setCheckInDate(START);
        search.setCheckOutDate(START.plusDays(1));
        return roomService.search(search);
    }

    private BookingStatus status(Booking booking) {
        return bookings.findById(booking.getId()).orElseThrow().getStatus();
    }

    private Booking book(String username, LocalDate checkIn, LocalDate checkOut) {
        BookingRequest request = new BookingRequest();
        request.setCheckInDate(checkIn);
        request.setCheckOutDate(checkOut);
        request.setGuestCount(1);
        request.setCustomerName("Test");
        request.setCustomerPhone("0900000000");
        return bookingService.createBooking(room.getId(), username, request);
    }
}
