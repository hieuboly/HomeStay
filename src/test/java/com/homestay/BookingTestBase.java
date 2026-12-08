package com.homestay;

import com.homestay.account.AccountService;
import com.homestay.account.RegistrationRequest;
import com.homestay.booking.Booking;
import com.homestay.booking.BookingRequest;
import com.homestay.booking.BookingService;
import com.homestay.booking.BookingStatus;
import com.homestay.room.HomestayRequest;
import com.homestay.room.HomestayService;
import com.homestay.room.Room;
import com.homestay.room.RoomRequest;
import com.homestay.room.RoomService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Dữ liệu mẫu cho test có commit thật: một phòng và hai khách alice, bob. */
@SpringBootTest
@ActiveProfiles("test")
public abstract class BookingTestBase {
    protected static final LocalDate START = LocalDate.now().plusDays(10);

    @Autowired protected BookingService bookingService;
    @Autowired protected RoomService roomService;
    @Autowired protected HomestayService homestayService;
    @Autowired protected AccountService accountService;
    @Autowired protected JdbcTemplate jdbc;

    protected Long homestayId;
    protected Room room;

    @BeforeEach
    protected void setUp() {
        cleanUp();
        HomestayRequest homestay = new HomestayRequest();
        homestay.setName("Test");
        homestay.setCity("TestCity");
        homestay.setAddress("Test");
        homestay.setRating(5);
        homestay.setImageUrl("x");
        homestayId = homestayService.create(homestay).getId();
        room = createRoom("100");
        for (String name : List.of("alice", "bob")) {
            RegistrationRequest user = new RegistrationRequest();
            user.setUsername(name);
            user.setEmail(name + "@test.vn");
            user.setPassword("password1");
            accountService.register(user);
        }
    }

    @AfterEach
    protected void cleanUp() {
        jdbc.update("delete from bookings");
        jdbc.update("delete from payments");
        jdbc.update("delete from EVENT_PUBLICATION");
        jdbc.update("delete from rooms where homestay_id in (select id from homestays where city = 'TestCity')");
        jdbc.update("delete from homestays where city = 'TestCity'");
        jdbc.update("delete from users");
    }

    protected Room createRoom(String price) {
        RoomRequest request = new RoomRequest();
        request.setHomestayId(homestayId);
        request.setTitle("Test");
        request.setPricePerNight(new BigDecimal(price));
        request.setMaxGuests(2);
        request.setBedrooms(1);
        request.setBathrooms(1);
        request.setImageUrl("x");
        return roomService.create(request);
    }

    protected BookingStatus statusOf(Booking booking) {
        return BookingStatus.valueOf(jdbc.queryForObject(
            "select status from bookings where id = ?", String.class, booking.getId()));
    }

    protected Booking book(String username, LocalDate checkIn, LocalDate checkOut) {
        return book(room, username, checkIn, checkOut);
    }

    protected Booking book(Room room, String username, LocalDate checkIn, LocalDate checkOut) {
        BookingRequest request = new BookingRequest();
        request.setCheckInDate(checkIn);
        request.setCheckOutDate(checkOut);
        request.setGuestCount(1);
        request.setCustomerName("Test");
        request.setCustomerPhone("0900000000");
        return bookingService.createBooking(room.getId(), username, request);
    }
}
