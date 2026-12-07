package com.homestay.payment;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Một lần thử thanh toán. Một booking có thể có nhiều lần thử. */
@Entity
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String txnRef;

    @Column(nullable = false)
    private Long bookingId;

    @Column(nullable = false, length = 20)
    private String gateway;

    @Column(nullable = false)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    @Column(length = 100)
    private String gatewayTransactionNo;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    boolean isCollected() {
        return status != PaymentStatus.PENDING && status != PaymentStatus.FAILED;
    }
}
