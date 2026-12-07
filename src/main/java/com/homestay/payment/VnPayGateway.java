package com.homestay.payment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Adapter cho VNPay API 2.1.0. Chỉ bật khi đã cấu hình mã website (tmn-code). */
@Component
@Order(1)
@ConditionalOnExpression("!'${app.payment.vnpay.tmn-code:}'.isBlank()")
class VnPayGateway implements PaymentGateway {

    static final String CODE = "vnpay";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    private final String tmnCode;
    private final SecretKeySpec key;
    private final String payUrl;
    private final String baseUrl;
    private final Clock clock;

    VnPayGateway(@Value("${app.payment.vnpay.tmn-code}") String tmnCode,
                 @Value("${app.payment.vnpay.hash-secret}") String hashSecret,
                 @Value("${app.payment.vnpay.pay-url}") String payUrl,
                 @Value("${app.base-url}") String baseUrl,
                 Clock clock) {
        this.tmnCode = tmnCode;
        // Secret rỗng sẽ báo lỗi ngay khi khởi động.
        this.key = new SecretKeySpec(hashSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
        this.payUrl = payUrl;
        this.baseUrl = baseUrl;
        this.clock = clock;
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String label() {
        return "VNPay";
    }

    @Override
    public String createPaymentUrl(Payment payment, String clientIp) {
        ZonedDateTime now = ZonedDateTime.now(clock).withZoneSameInstant(VIETNAM);
        Map<String, String> params = new TreeMap<>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", tmnCode);
        params.put("vnp_Amount", String.valueOf(payment.getAmount().movePointRight(2).longValueExact()));
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_TxnRef", payment.getTxnRef());
        params.put("vnp_OrderInfo", "Thanh toan dat phong " + payment.getBookingId());
        params.put("vnp_OrderType", "other");
        params.put("vnp_Locale", "vn");
        params.put("vnp_ReturnUrl", baseUrl + "/payments/vnpay/return");
        params.put("vnp_IpAddr", clientIp);
        params.put("vnp_CreateDate", now.format(TIME));
        params.put("vnp_ExpireDate", now.plusMinutes(15).format(TIME));
        String query = toQuery(params);
        return payUrl + "?" + query + "&vnp_SecureHash=" + sign(query);
    }

    /** Trả về rỗng nếu chữ ký hoặc dữ liệu không hợp lệ. */
    Optional<PaymentResult> verify(Map<String, String> callback) {
        Map<String, String> params = new TreeMap<>();
        callback.forEach((name, value) -> {
            if (name.startsWith("vnp_") && !value.isEmpty()
                && !name.equals("vnp_SecureHash") && !name.equals("vnp_SecureHashType")) {
                params.put(name, value);
            }
        });
        String received = callback.getOrDefault("vnp_SecureHash", "").toLowerCase(Locale.ROOT);
        boolean trusted = MessageDigest.isEqual(
            sign(toQuery(params)).getBytes(StandardCharsets.UTF_8), received.getBytes(StandardCharsets.UTF_8));
        if (!trusted || !tmnCode.equals(params.get("vnp_TmnCode"))
            || !params.containsKey("vnp_TxnRef") || !params.containsKey("vnp_Amount")) {
            return Optional.empty();
        }
        boolean success = "00".equals(params.get("vnp_ResponseCode"))
            && "00".equals(params.get("vnp_TransactionStatus"));
        return Optional.of(new PaymentResult(CODE, params.get("vnp_TxnRef"),
            new BigDecimal(params.get("vnp_Amount")).movePointLeft(2), success, params.get("vnp_TransactionNo")));
    }

    String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(key);
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Cannot sign VNPay request", ex);
        }
    }

    static String toQuery(Map<String, String> sortedParams) {
        return sortedParams.entrySet().stream()
            .map(entry -> entry.getKey() + "=" + URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8))
            .collect(Collectors.joining("&"));
    }
}
