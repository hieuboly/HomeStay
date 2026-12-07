package com.homestay.service;

import com.homestay.domain.BookingPolicy;
import com.homestay.domain.BookingStatus;
import com.homestay.dto.BookingRequest;
import com.homestay.entity.Booking;
import com.homestay.entity.Room;
import com.homestay.entity.User;
import com.homestay.exception.BusinessException;
import com.homestay.exception.NotFoundException;
import com.homestay.repository.BookingRepository;
import com.homestay.repository.RoomRepository;
import com.homestay.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class BookingService {

    private static final int PAGE_SIZE = 20;

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final Clock clock;
    private final Duration pendingHold;
    private final BookingPolicy bookingPolicy = new BookingPolicy();

    public BookingService(BookingRepository bookingRepository, RoomRepository roomRepository,
                          UserRepository userRepository, Clock clock,
                          @Value("${app.booking.pending-hold:24h}") Duration pendingHold) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.clock = clock;
        this.pendingHold = pendingHold;
    }

    @Transactional
    public Booking createBooking(Long roomId, String username, BookingRequest request) {
        // Phải khóa phòng trước mọi truy vấn khác để hai lượt đặt cùng phòng chạy lần lượt.
        Room room = roomRepository.findByIdForUpdate(roomId).filter(Room::isActive)
            .orElseThrow(() -> new BusinessException("Phòng hiện không khả dụng."));
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new IllegalStateException("Authenticated user was not found"));
        LocalDate checkIn = request.getCheckInDate();
        LocalDate checkOut = request.getCheckOutDate();
        bookingPolicy.validate(LocalDate.now(clock), room.getMaxGuests(), checkIn, checkOut, request.getGuestCount());
        if (bookingRepository.existsOverlapping(roomId, checkIn, checkOut, BookingStatus.OCCUPYING)) {
            throw new BusinessException("Phòng đã được đặt trong khoảng thời gian này.");
        }

        return bookingRepository.save(Booking.builder()
            .room(room)
            .user(user)
            .checkInDate(checkIn)
            .checkOutDate(checkOut)
            .guestCount(request.getGuestCount())
            .totalPrice(bookingPolicy.calculatePrice(room.getPricePerNight(), checkIn, checkOut))
            .status(BookingStatus.PENDING)
            .createdAt(LocalDateTime.now(clock))
            .customerName(request.getCustomerName())
            .customerPhone(request.getCustomerPhone())
            .notes(request.getNotes())
            .build());
    }

    public Page<Booking> getBookings(int page) {
        return bookingRepository.findAllByOrderByIdDesc(PageRequest.of(Math.max(page, 0), PAGE_SIZE));
    }

    @Transactional(readOnly = true)
    public Booking getBookingById(Long bookingId, String username, boolean administrator) {
        Booking booking = bookingRepository.findWithDetailsById(bookingId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy đặt phòng."));
        if (!administrator) {
            requireOwner(booking, username);
        }
        return booking;
    }

    @Transactional(readOnly = true)
    public List<Booking> getBookingHistory(String username) {
        return bookingRepository.findByUser_UsernameOrderByCheckInDateDesc(username);
    }

    @Transactional
    public void confirm(Long bookingId) {
        lockBooking(bookingId).confirm();
    }

    @Transactional
    public void cancelByAdmin(Long bookingId) {
        lockBooking(bookingId).cancel();
    }

    @Transactional
    public void cancelByGuest(Long bookingId, String username) {
        Booking booking = lockBooking(bookingId);
        requireOwner(booking, username);
        if (!booking.isCancellableByGuest(LocalDate.now(clock))) {
            throw new BusinessException("Không thể hủy đặt phòng này.");
        }
        booking.cancel();
    }

    /** Nhả phòng của các lượt đặt chờ quá lâu mà không được xác nhận. */
    @Scheduled(fixedDelayString = "${app.booking.expiry-check-interval:5m}")
    @Transactional
    public void expirePendingBookings() {
        bookingRepository.expirePendingCreatedBefore(LocalDateTime.now(clock).minus(pendingHold));
    }

    private Booking lockBooking(Long bookingId) {
        return bookingRepository.findByIdForUpdate(bookingId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy đặt phòng."));
    }

    private void requireOwner(Booking booking, String username) {
        if (!booking.getUser().getUsername().equals(username)) {
            throw new AccessDeniedException("Bạn không có quyền với đặt phòng này.");
        }
    }
}
