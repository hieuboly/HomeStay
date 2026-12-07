package com.homestay.payment;

import java.math.BigDecimal;

/** Kết quả đã được xác thực từ cổng thanh toán. */
record PaymentResult(String gateway, String txnRef, BigDecimal amount, boolean success, String transactionNo) {
}
