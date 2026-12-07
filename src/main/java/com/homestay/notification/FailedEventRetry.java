package com.homestay.notification;

import org.springframework.modulith.events.FailedEventPublications;
import org.springframework.modulith.events.ResubmissionOptions;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Định kỳ xử lý lại các event bị lỗi trong outbox, tối đa 10 lần mỗi event. */
@Component
class FailedEventRetry {

    private static final int MAX_ATTEMPTS = 10;

    private final FailedEventPublications failedEvents;

    FailedEventRetry(FailedEventPublications failedEvents) {
        this.failedEvents = failedEvents;
    }

    @Scheduled(fixedDelayString = "${app.events.retry-interval:1m}", initialDelayString = "${app.events.retry-interval:1m}")
    void retry() {
        failedEvents.resubmit(ResubmissionOptions.defaults()
            .withFilter(event -> event.getCompletionAttempts() < MAX_ATTEMPTS));
    }
}
