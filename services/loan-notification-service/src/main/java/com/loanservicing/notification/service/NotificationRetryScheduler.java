package com.loanservicing.notification.service;

import com.loanservicing.notification.domain.NotificationDelivery;
import com.loanservicing.notification.domain.NotificationStatus;
import com.loanservicing.notification.repository.NotificationDeliveryRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationRetryScheduler {

    private static final int MAX_ATTEMPTS = 3;

    private final NotificationDeliveryRepository repository;
    private final NotificationDeliveryService notificationService;

    @Scheduled(fixedDelay = 30000)
    public void retryFailedNotifications() {

        log.info("Checking for failed notifications to retry");

        List<NotificationDelivery> failedNotifications =
                repository.findRetryableNotifications(
                        NotificationStatus.FAILED,
                        MAX_ATTEMPTS);

        if (failedNotifications.isEmpty()) {
            log.info("No notifications eligible for retry");
            return;
        }

        for (NotificationDelivery notification : failedNotifications) {
            try {
                log.info(
                        "Retrying notification ID: {}, current attempts: {}",
                        notification.getId(),
                        notification.getAttempts());

                notificationService.sendNotification(notification.getId());

            } catch (Exception ex) {
                log.error(
                        "Retry failed for notification ID: {}",
                        notification.getId(),
                        ex);
            }
        }
    }
}