package com.homestay.payment;

public enum PaymentStatus {
    PENDING,
    FAILED,
    SUCCEEDED,
    /** Đã thu tiền nhưng booking không dùng tới; admin phải hoàn tiền qua cổng thanh toán. */
    REFUND_REQUIRED,
    REFUNDED
}
