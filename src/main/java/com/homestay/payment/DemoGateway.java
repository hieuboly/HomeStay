package com.homestay.payment;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Cổng giả lập để demo, KHÔNG thu tiền thật. Không được bật khi chạy thật. */
@Component
@Order(2)
@ConditionalOnBooleanProperty("app.payment.demo-enabled")
class DemoGateway implements PaymentGateway {

    static final String CODE = "demo";

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String label() {
        return "Thanh toán giả lập";
    }

    @Override
    public String createPaymentUrl(Payment payment, String clientIp) {
        return "/payments/demo/" + payment.getTxnRef();
    }
}
