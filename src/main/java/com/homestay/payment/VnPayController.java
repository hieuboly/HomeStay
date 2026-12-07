package com.homestay.payment;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

/** Không cần đăng nhập: dữ liệu được xác thực bằng chữ ký của VNPay. */
@Controller
@ConditionalOnExpression("!'${app.payment.vnpay.tmn-code:}'.isBlank()")
class VnPayController {

    private final VnPayGateway gateway;
    private final PaymentService paymentService;

    VnPayController(VnPayGateway gateway, PaymentService paymentService) {
        this.gateway = gateway;
        this.paymentService = paymentService;
    }

    /** Trình duyệt của khách quay về. Cũng ghi nhận kết quả, vì VNPay không gọi được IPN tới localhost. */
    @GetMapping("/payments/vnpay/return")
    String customerReturn(@RequestParam Map<String, String> params, RedirectAttributes redirect) {
        PaymentResult result = gateway.verify(params).orElse(null);
        if (result == null) {
            redirect.addFlashAttribute("errorMessage", "Kết quả thanh toán không hợp lệ.");
            return "redirect:/profile";
        }
        PaymentService.Outcome outcome = paymentService.record(result);
        if (outcome == PaymentService.Outcome.NOT_FOUND || outcome == PaymentService.Outcome.WRONG_AMOUNT) {
            redirect.addFlashAttribute("errorMessage", "Giao dịch không khớp với đặt phòng.");
            return "redirect:/profile";
        }
        Payment payment = paymentService.getByTxnRef(result.txnRef());
        redirect.addFlashAttribute("errorMessage", PaymentService.problemMessage(payment));
        return "redirect:/booking/success/" + payment.getBookingId();
    }

    /** VNPay gọi trực tiếp từ server; mã trả về theo quy định của VNPay. */
    @GetMapping("/payments/vnpay/ipn")
    @ResponseBody
    Map<String, String> ipn(@RequestParam Map<String, String> params) {
        return gateway.verify(params).map(result -> switch (paymentService.record(result)) {
            case RECORDED -> reply("00", "Confirm Success");
            case ALREADY_RECORDED -> reply("02", "Order already confirmed");
            case NOT_FOUND -> reply("01", "Order not found");
            case WRONG_AMOUNT -> reply("04", "Invalid amount");
        }).orElseGet(() -> reply("97", "Invalid signature"));
    }

    private static Map<String, String> reply(String code, String message) {
        return Map.of("RspCode", code, "Message", message);
    }
}
