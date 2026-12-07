package com.homestay.payment;

import com.homestay.BookingTestBase;
import com.homestay.booking.Booking;
import com.homestay.booking.BookingStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class PaymentFlowTest extends BookingTestBase {
    @Autowired MockMvc mvc;
    @Autowired VnPayGateway vnPay;
    @Autowired PaymentRepository payments;

    @Test
    void vnPaySuccessConfirmsBookingOnceEvenWhenReportedTwice() throws Exception {
        Booking booking = book("alice", START, START.plusDays(2));
        Map<String, String> callback = callback(payWithVnPay(booking), "00");

        mvc.perform(get(URI.create("/payments/vnpay/return?" + signed(callback))))
            .andExpect(redirectedUrl("/booking/success/" + booking.getId()));
        ipn(signed(callback), "02");

        assertThat(statusOf(booking)).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(payments.findAll()).extracting(Payment::getStatus).containsExactly(PaymentStatus.SUCCEEDED);
        mvc.perform(get("/booking/success/" + booking.getId()).with(user("alice"))).andExpect(status().isOk())
            .andExpect(content().string(containsString("Đã thanh toán trực tuyến")));
    }

    @Test
    void rejectsForgedOrMismatchedCallbacks() throws Exception {
        Booking booking = book("alice", START, START.plusDays(2));
        Map<String, String> callback = callback(payWithVnPay(booking), "24");
        String signedFailure = signed(callback);

        ipn(signedFailure.replace("ResponseCode=24", "ResponseCode=00"), "97");
        ipn(VnPayGateway.toQuery(callback), "97");
        callback.put("vnp_ResponseCode", "00");
        callback.put("vnp_TransactionStatus", "00");
        callback.put("vnp_Amount", "100");
        ipn(signed(callback), "04");
        callback.put("vnp_TxnRef", "unknown");
        ipn(signed(callback), "01");

        assertThat(statusOf(booking)).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void failedPaymentLeavesBookingPayable() throws Exception {
        Booking booking = book("alice", START, START.plusDays(2));

        ipn(signed(callback(payWithVnPay(booking), "24")), "00");
        assertThat(statusOf(booking)).isEqualTo(BookingStatus.PENDING);

        ipn(signed(callback(payWithVnPay(booking), "00")), "00");
        assertThat(statusOf(booking)).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void lateAndDuplicatePaymentsAndCancelledPaidBookingsNeedRefund() throws Exception {
        Booking cancelled = book("alice", START, START.plusDays(1));
        Map<String, String> late = payWithVnPay(cancelled);
        bookingService.cancelByGuest(cancelled.getId(), "alice");
        ipn(signed(callback(late, "00")), "00");
        assertThat(statusOf(cancelled)).isEqualTo(BookingStatus.CANCELLED);
        assertThat(refunds()).isEqualTo(1);

        Booking paidTwice = book("alice", START, START.plusDays(1));
        Map<String, String> first = payWithVnPay(paidTwice);
        Map<String, String> second = payWithVnPay(paidTwice);
        ipn(signed(callback(first, "00")), "00");
        ipn(signed(callback(second, "00")), "00");
        assertThat(refunds()).isEqualTo(2);

        bookingService.cancelByAdmin(paidTwice.getId());
        assertThat(refunds()).isEqualTo(3);

        Long paymentId = payments.findByStatusOrderById(PaymentStatus.REFUND_REQUIRED).getFirst().getId();
        mvc.perform(get("/admin").with(user("admin").roles("ADMIN"))).andExpect(status().isOk())
            .andExpect(content().string(containsString("/admin/payments/" + paymentId + "/refunded")));
        mvc.perform(post("/admin/payments/" + paymentId + "/refunded").with(user("admin").roles("ADMIN")).with(csrf()));
        assertThat(refunds()).isEqualTo(2);
    }

    @Test
    void demoGatewayOnlyCompletesItsOwnPayments() throws Exception {
        Booking booking = book("alice", START, START.plusDays(2));
        String vnPayRef = payWithVnPay(booking).get("vnp_TxnRef");
        mvc.perform(post("/payments/demo/" + vnPayRef).param("success", "true").with(user("alice")).with(csrf()))
            .andExpect(status().isNotFound());

        String demoUrl = mvc.perform(post("/bookings/" + booking.getId() + "/pay").param("method", "demo")
            .with(user("alice")).with(csrf())).andReturn().getResponse().getRedirectedUrl();
        mvc.perform(get(demoUrl).with(user("alice"))).andExpect(status().isOk());
        mvc.perform(post(demoUrl).param("success", "true").with(user("alice")).with(csrf()))
            .andExpect(redirectedUrl("/booking/success/" + booking.getId()));
        assertThat(statusOf(booking)).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void cannotPayForSomeoneElsesBooking() {
        Booking booking = book("alice", START, START.plusDays(1));
        assertThatThrownBy(() -> bookingService.startPayment(booking.getId(), "bob", "vnpay", "127.0.0.1"))
            .isInstanceOf(AccessDeniedException.class);
    }

    private int refunds() {
        return payments.findByStatusOrderById(PaymentStatus.REFUND_REQUIRED).size();
    }

    /** Trả về các tham số đã gửi sang VNPay, sau khi kiểm tra chữ ký của yêu cầu. */
    private Map<String, String> payWithVnPay(Booking booking) {
        String url = bookingService.startPayment(booking.getId(), booking.getUser().getUsername(), "vnpay", "127.0.0.1");
        Map<String, String> params = new TreeMap<>();
        UriComponentsBuilder.fromUriString(url).build().getQueryParams().toSingleValueMap()
            .forEach((name, value) -> params.put(name, URLDecoder.decode(value, StandardCharsets.UTF_8)));
        assertThat(params.remove("vnp_SecureHash")).isEqualTo(vnPay.sign(VnPayGateway.toQuery(params)));
        assertThat(params.get("vnp_Amount")).isEqualTo(
            booking.getTotalPrice().movePointRight(2).toBigInteger().toString());
        return params;
    }

    private Map<String, String> callback(Map<String, String> request, String responseCode) {
        return new TreeMap<>(Map.of(
            "vnp_TmnCode", request.get("vnp_TmnCode"),
            "vnp_TxnRef", request.get("vnp_TxnRef"),
            "vnp_Amount", request.get("vnp_Amount"),
            "vnp_OrderInfo", request.get("vnp_OrderInfo"),
            "vnp_TransactionNo", "14000000",
            "vnp_ResponseCode", responseCode,
            "vnp_TransactionStatus", "00".equals(responseCode) ? "00" : "02"));
    }

    private String signed(Map<String, String> params) {
        String query = VnPayGateway.toQuery(params);
        // MockMvc không giải mã "+" thành dấu cách như Tomcat.
        return query.replace("+", "%20") + "&vnp_SecureHash=" + vnPay.sign(query);
    }

    private void ipn(String query, String expectedCode) throws Exception {
        mvc.perform(get(URI.create("/payments/vnpay/ipn?" + query))).andExpect(status().isOk())
            .andExpect(content().string(containsString("\"RspCode\":\"" + expectedCode + "\"")));
    }
}
