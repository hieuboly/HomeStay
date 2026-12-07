package com.homestay.payment;

import com.homestay.shared.NotFoundException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@ConditionalOnBooleanProperty("app.payment.demo-enabled")
class DemoGatewayController {

    private final PaymentService paymentService;

    DemoGatewayController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/payments/demo/{txnRef}")
    String page(@PathVariable String txnRef, Model model) {
        model.addAttribute("payment", getDemoPayment(txnRef));
        return "payment-demo";
    }

    @PostMapping("/payments/demo/{txnRef}")
    String complete(@PathVariable String txnRef, @RequestParam boolean success, RedirectAttributes redirect) {
        Payment payment = getDemoPayment(txnRef);
        paymentService.record(new PaymentResult(DemoGateway.CODE, txnRef, payment.getAmount(), success, "DEMO"));
        redirect.addFlashAttribute("errorMessage", PaymentService.problemMessage(paymentService.getByTxnRef(txnRef)));
        return "redirect:/booking/success/" + payment.getBookingId();
    }

    private Payment getDemoPayment(String txnRef) {
        Payment payment = paymentService.getByTxnRef(txnRef);
        if (!payment.getGateway().equals(DemoGateway.CODE)) {
            throw new NotFoundException("Không tìm thấy giao dịch.");
        }
        return payment;
    }
}
