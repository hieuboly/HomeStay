package com.homestay.payment;

/** Strategy: thêm cổng thanh toán mới (ví dụ MoMo) bằng cách thêm một lớp cài đặt interface này. */
interface PaymentGateway {
    String code();

    String label();

    /** URL để chuyển khách sang trang thanh toán. */
    String createPaymentUrl(Payment payment, String clientIp);
}
