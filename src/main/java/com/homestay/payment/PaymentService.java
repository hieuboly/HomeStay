package com.homestay.payment;

import com.homestay.shared.BusinessException;
import com.homestay.shared.NotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {

    enum Outcome { RECORDED, ALREADY_RECORDED, NOT_FOUND, WRONG_AMOUNT }

    private final PaymentRepository paymentRepository;
    private final List<PaymentGateway> gateways;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    PaymentService(PaymentRepository paymentRepository, List<PaymentGateway> gateways,
                   ApplicationEventPublisher events, Clock clock) {
        this.paymentRepository = paymentRepository;
        this.gateways = gateways;
        this.events = events;
        this.clock = clock;
    }

    /** Các cổng đang được bật. */
    public List<PaymentMethod> getMethods() {
        return gateways.stream().map(gateway -> new PaymentMethod(gateway.code(), gateway.label())).toList();
    }

    /** Tạo một lần thanh toán và trả về URL để chuyển khách tới cổng thanh toán. */
    @Transactional(propagation = Propagation.MANDATORY)
    public String start(Long bookingId, BigDecimal amount, String method, String clientIp) {
        PaymentGateway gateway = gateways.stream().filter(candidate -> candidate.code().equals(method)).findFirst()
            .orElseThrow(() -> new BusinessException("Phương thức thanh toán không được hỗ trợ."));
        Payment payment = paymentRepository.save(Payment.builder()
            .txnRef(UUID.randomUUID().toString().replace("-", ""))
            .bookingId(bookingId)
            .gateway(gateway.code())
            .amount(amount)
            .status(PaymentStatus.PENDING)
            .createdAt(LocalDateTime.now(clock))
            .build());
        return gateway.createPaymentUrl(payment, clientIp);
    }

    /**
     * Ghi nhận kết quả từ cổng thanh toán. Gọi lặp lại vẫn an toàn, vì cổng có thể báo cùng
     * một kết quả nhiều lần (trình duyệt quay về và server gọi server).
     */
    @Transactional
    Outcome record(PaymentResult result) {
        Payment payment = paymentRepository.findByTxnRefForUpdate(result.txnRef())
            .filter(candidate -> candidate.getGateway().equals(result.gateway())).orElse(null);
        if (payment == null) {
            return Outcome.NOT_FOUND;
        }
        if (payment.getAmount().compareTo(result.amount()) != 0) {
            return Outcome.WRONG_AMOUNT;
        }
        if (payment.isCollected() || (!result.success() && payment.getStatus() == PaymentStatus.FAILED)) {
            return Outcome.ALREADY_RECORDED;
        }
        payment.setGatewayTransactionNo(result.transactionNo());
        payment.setStatus(result.success() ? PaymentStatus.SUCCEEDED : PaymentStatus.FAILED);
        if (result.success()) {
            events.publishEvent(new PaymentCompleted(payment.getId(), payment.getBookingId()));
        }
        return Outcome.RECORDED;
    }

    Payment getByTxnRef(String txnRef) {
        return paymentRepository.findByTxnRef(txnRef)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy giao dịch."));
    }

    /** Thông báo cho khách khi quay về từ cổng thanh toán; null nếu mọi thứ bình thường. */
    static String problemMessage(Payment payment) {
        return switch (payment.getStatus()) {
            case PENDING, FAILED -> "Thanh toán chưa thành công, bạn có thể thử lại.";
            case REFUND_REQUIRED -> "Chúng tôi đã nhận tiền nhưng đặt phòng không còn cần thanh toán. Bạn sẽ được hoàn tiền.";
            case SUCCEEDED, REFUNDED -> null;
        };
    }

    /** Tiền của lần thanh toán này không dùng được (booking đã hủy, hết hạn hoặc đã trả rồi). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void requireRefund(Long paymentId) {
        paymentRepository.findById(paymentId).orElseThrow().setStatus(PaymentStatus.REFUND_REQUIRED);
    }

    /** Booking đã trả tiền bị hủy. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void requireRefundForBooking(Long bookingId) {
        paymentRepository.findByBookingIdAndStatus(bookingId, PaymentStatus.SUCCEEDED)
            .forEach(payment -> payment.setStatus(PaymentStatus.REFUND_REQUIRED));
    }

    public List<Payment> getRefundsRequired() {
        return paymentRepository.findByStatusOrderById(PaymentStatus.REFUND_REQUIRED);
    }

    /** Admin xác nhận đã hoàn tiền trên trang của cổng thanh toán. */
    @Transactional
    public void markRefunded(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy giao dịch."));
        if (payment.getStatus() != PaymentStatus.REFUND_REQUIRED) {
            throw new BusinessException("Giao dịch này không cần hoàn tiền.");
        }
        payment.setStatus(PaymentStatus.REFUNDED);
    }
}
