package com.homestay.booking;

import com.homestay.payment.PaymentCompleted;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
class PaymentListener {

    private final BookingService bookingService;

    PaymentListener(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /** Đồng bộ: tiền và trạng thái booking được lưu trong cùng một transaction. */
    @EventListener
    void on(PaymentCompleted event) {
        bookingService.applyPayment(event.bookingId(), event.paymentId());
    }
}
