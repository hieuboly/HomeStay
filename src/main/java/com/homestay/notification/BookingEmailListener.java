package com.homestay.notification;

import com.homestay.booking.BookingStatusChanged;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Gửi email khi booking đổi trạng thái. Chạy nền sau khi transaction của booking đã commit;
 * nếu lỗi, event vẫn nằm trong outbox để {@link FailedEventRetry} gửi lại.
 */
@Component
class BookingEmailListener {

    private static final Logger log = LoggerFactory.getLogger(BookingEmailListener.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final boolean mailEnabled;
    private final String from;

    BookingEmailListener(ObjectProvider<JavaMailSender> mailSender,
                         @Value("${spring.mail.host:}") String mailHost,
                         @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.mailEnabled = !mailHost.isBlank();
        this.from = from;
    }

    @ApplicationModuleListener
    void on(BookingStatusChanged event) {
        if (!mailEnabled) {
            log.info("Chưa cấu hình email, bỏ qua thông báo {} của booking {}", event.status(), event.bookingId());
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(event.email());
        message.setSubject("[StayNest] Đặt phòng #" + event.bookingId() + ": " + event.status().getLabel());
        message.setText("""
            Xin chào %s,

            %s

            Phòng: %s
            Nhận phòng: %s
            Trả phòng: %s
            Tổng tiền: %,.0f đ

            StayNest
            """.formatted(event.customerName(), describe(event), event.roomName(),
            event.checkInDate(), event.checkOutDate(), event.totalPrice()));
        mailSender.getObject().send(message);
        log.info("Đã gửi email {} cho booking {}", event.status(), event.bookingId());
    }

    private static String describe(BookingStatusChanged event) {
        return switch (event.status()) {
            case PENDING -> "Chúng tôi đã nhận yêu cầu đặt phòng. Thanh toán trực tuyến để được xác nhận ngay.";
            case CONFIRMED -> event.paid()
                ? "Chúng tôi đã nhận thanh toán và xác nhận đặt phòng của bạn."
                : "Đặt phòng của bạn đã được xác nhận.";
            case CANCELLED -> event.paid()
                ? "Đặt phòng đã được hủy. Chúng tôi sẽ hoàn lại tiền cho bạn."
                : "Đặt phòng đã được hủy.";
            case EXPIRED -> "Đặt phòng đã hết hạn vì chưa được xác nhận hoặc thanh toán kịp thời.";
        };
    }
}
