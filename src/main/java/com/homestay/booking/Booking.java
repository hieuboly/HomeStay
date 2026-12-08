package com.homestay.booking;

import com.homestay.account.User;
import com.homestay.room.Room;
import com.homestay.shared.BusinessException;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private LocalDate checkInDate;

    @Column(nullable = false)
    private LocalDate checkOutDate;

    @Column(nullable = false)
    private Integer guestCount;

    @Column(nullable = false)
    private BigDecimal totalPrice;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private BookingStatus status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime paidAt;

    @Column(nullable = false)
    private String customerName;

    @Column(nullable = false)
    private String customerPhone;

    @Column(length = 1000)
    private String notes;

    public void confirm() {
        if (status != BookingStatus.PENDING) {
            throw new BusinessException("Chỉ có thể xác nhận đặt phòng đang chờ.");
        }
        status = BookingStatus.CONFIRMED;
    }

    public void expire() {
        status = BookingStatus.EXPIRED;
    }

    void markPaid(LocalDateTime time) {
        paidAt = time;
    }

    public boolean isPaid() {
        return paidAt != null;
    }

    public boolean isPayable() {
        return status.isOccupying() && !isPaid();
    }

    public void cancel() {
        if (!status.isOccupying()) {
            throw new BusinessException("Đặt phòng này đã bị hủy hoặc hết hạn.");
        }
        status = BookingStatus.CANCELLED;
    }

    /** Khách chỉ được tự hủy trước ngày nhận phòng. */
    public boolean isCancellableByGuest(LocalDate today) {
        return status.isOccupying() && today.isBefore(checkInDate);
    }
}
