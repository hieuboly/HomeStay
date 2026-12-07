package com.homestay.notification;

import com.homestay.BookingTestBase;
import com.homestay.booking.Booking;
import com.homestay.booking.BookingStatus;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

@TestPropertySource(properties = "spring.mail.host=mocked")
class BookingEmailTest extends BookingTestBase {
    @MockitoBean JavaMailSender mailSender;
    @Autowired FailedEventRetry retry;

    @Test
    void failedEmailStaysInOutboxAndIsRetriedWithoutAffectingBooking() {
        doThrow(new MailSendException("SMTP down")).doNothing().when(mailSender).send(any(SimpleMailMessage.class));

        Booking booking = book("alice", START, START.plusDays(1));

        awaitOutbox("FAILED");
        assertThat(statusOf(booking)).isEqualTo(BookingStatus.PENDING);

        retry.retry();

        awaitOutbox("COMPLETED");
        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, timeout(5000).times(2)).send(sent.capture());
        assertThat(sent.getValue().getTo()).containsExactly("alice@test.vn");
        assertThat(sent.getValue().getSubject()).contains("Chờ xác nhận");
    }

    private void awaitOutbox(String expected) {
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(
            jdbc.queryForList("select STATUS from EVENT_PUBLICATION", String.class)).containsExactly(expected));
    }
}
