package com.homestay.payment;

/** Đã thu tiền thành công. Được xử lý đồng bộ, cùng transaction với việc ghi nhận thanh toán. */
public record PaymentCompleted(Long paymentId, Long bookingId) {
}
