package com.homestay.service;

import com.homestay.entity.Booking;
import com.homestay.dto.BookingRequest;
import com.homestay.domain.BookingPolicy;
import com.homestay.entity.Room;
import com.homestay.entity.User;
import com.homestay.repository.BookingRepository;
import com.homestay.repository.RoomRepository;
import com.homestay.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final BookingPolicy bookingPolicy = new BookingPolicy();

    public BookingService(BookingRepository bookingRepository, RoomRepository roomRepository, UserRepository userRepository) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Booking createBooking(Long roomId, String username, BookingRequest request) {
        Room room = roomRepository.findByIdForUpdate(roomId).filter(Room::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Phòng hiện không khả dụng."));
        User user = username == null ? null : userRepository.findByUsername(username).orElse(null);
        LocalDate checkInDate = request.getCheckInDate();
        LocalDate checkOutDate = request.getCheckOutDate();
        BigDecimal totalPrice = bookingPolicy.calculatePrice(
            room.getPricePerNight(), room.getMaxGuests(), checkInDate, checkOutDate, request.getGuestCount());
        if (bookingRepository.existsByRoom_IdAndStatusNotAndCheckInDateLessThanAndCheckOutDateGreaterThan(
            roomId, "CANCELLED", checkOutDate, checkInDate)) {
            throw new IllegalArgumentException("Phòng đã được đặt trong khoảng thời gian này.");
        }

        Booking booking = Booking.builder()
            .room(room)
            .user(user)
            .checkInDate(checkInDate)
            .checkOutDate(checkOutDate)
            .guestCount(request.getGuestCount())
            .totalPrice(totalPrice)
            .status("PENDING")
            .customerName(request.getCustomerName())
            .customerPhone(request.getCustomerPhone())
            .notes(request.getNotes())
            .build();

        return bookingRepository.save(booking);
    }

    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Booking getBookingById(Long bookingId, String username, boolean administrator) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đặt phòng."));
        if (!administrator && (booking.getUser() == null || !booking.getUser().getUsername().equals(username))) {
            throw new AccessDeniedException("Bạn không có quyền xem đặt phòng này.");
        }
        return booking;
    }

    @Transactional(readOnly = true)
    public List<Booking> getBookingHistory(String username) {
        return bookingRepository.findByUser_UsernameOrderByCheckInDateDesc(username);
    }
}
