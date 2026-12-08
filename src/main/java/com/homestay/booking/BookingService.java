package com.homestay.booking;

import com.homestay.payment.PaymentService;
import com.homestay.room.Room;
import com.homestay.account.User;
import com.homestay.shared.BusinessException;
import com.homestay.shared.NotFoundException;
import com.homestay.room.RoomService;
import com.homestay.account.AccountService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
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
    private final RoomService roomService;
    private final AccountService accountService;
    private final PaymentService paymentService;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final Duration pendingHold;
    private final BookingPolicy bookingPolicy = new BookingPolicy();

    public BookingService(BookingRepository bookingRepository, RoomService roomService,
                          AccountService accountService, PaymentService paymentService,
                          ApplicationEventPublisher events, Clock clock,
                          @Value("${app.booking.pending-hold:2h}") Duration pendingHold) {
        this.bookingRepository = bookingRepository;
        this.roomService = roomService;
        this.accountService = accountService;
        this.paymentService = paymentService;
        this.events = events;
        this.clock = clock;
        this.pendingHold = pendingHold;
    }

    @Transactional
    public Booking createBooking(Long roomId, String username, BookingRequest request) {
        // Phải khóa phòng rồi tới người đặt trước mọi truy vấn khác, để các phép kiểm tra dưới đây thấy dữ liệu mới nhất.
        Room room = roomService.lockActiveRoom(roomId);
        User user = accountService.lockUser(username);
        LocalDate checkIn = request.getCheckInDate();
        LocalDate checkOut = request.getCheckOutDate();
        bookingPolicy.validate(LocalDate.now(clock), room.getMaxGuests(), checkIn, checkOut, request.getGuestCount());
        bookingPolicy.validatePendingCount(
            bookingRepository.countByUser_IdAndStatus(user.getId(), BookingStatus.PENDING));
        if (bookingRepository.existsOverlapping(roomId, checkIn, checkOut, BookingStatus.OCCUPYING)) {
            throw new BusinessException("Phòng đã được đặt trong khoảng thời gian này.");
        }

        Booking booking = bookingRepository.save(Booking.builder()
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
        publishStatus(booking);
        return booking;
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
        Booking booking = lockBooking(bookingId);
        booking.confirm();
        publishStatus(booking);
    }

    @Transactional
    public void cancelByAdmin(Long bookingId) {
        cancel(lockBooking(bookingId));
    }

    @Transactional
    public void cancelByGuest(Long bookingId, String username) {
        Booking booking = lockBooking(bookingId);
        requireOwner(booking, username);
        if (!booking.isCancellableByGuest(LocalDate.now(clock))) {
            throw new BusinessException("Không thể hủy đặt phòng này.");
        }
        cancel(booking);
    }

    /** Trả về URL của cổng thanh toán. */
    @Transactional
    public String startPayment(Long bookingId, String username, String method, String clientIp) {
        Booking booking = lockBooking(bookingId);
        requireOwner(booking, username);
        if (!booking.isPayable()) {
            throw new BusinessException("Đặt phòng này không cần thanh toán.");
        }
        return paymentService.start(bookingId, booking.getTotalPrice(), method, clientIp);
    }

    /** Tiền đã thu nên không được ném lỗi nghiệp vụ: trường hợp không dùng được thì chuyển sang hoàn tiền. */
    @Transactional(propagation = Propagation.MANDATORY)
    void applyPayment(Long bookingId, Long paymentId) {
        Booking booking = lockBooking(bookingId);
        if (!booking.isPayable()) {
            paymentService.requireRefund(paymentId);
            return;
        }
        booking.markPaid(LocalDateTime.now(clock));
        if (booking.getStatus() == BookingStatus.PENDING) {
            booking.confirm();
            publishStatus(booking);
        }
    }

    /** Nhả phòng của các lượt đặt chờ quá lâu mà không được xác nhận. */
    @Scheduled(fixedDelayString = "${app.booking.expiry-check-interval:5m}")
    @Transactional
    public void expirePendingBookings() {
        bookingRepository.findStalePendingForUpdate(LocalDateTime.now(clock).minus(pendingHold)).forEach(booking -> {
            booking.expire();
            publishStatus(booking);
        });
    }

    private void cancel(Booking booking) {
        booking.cancel();
        if (booking.isPaid()) {
            paymentService.requireRefundForBooking(booking.getId());
        }
        publishStatus(booking);
    }

    private void publishStatus(Booking booking) {
        events.publishEvent(BookingStatusChanged.of(booking));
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
