package com.loanservicing.notification.service;

import com.loanservicing.notification.event.LoanNotificationEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class LoanNotificationConsumer {

    private final NotificationDeliveryService
            notificationDeliveryService;

    @KafkaListener(
            topics = "loan-notification-events",
            groupId = "loan-notification-group"
    )
    public void consume(LoanNotificationEvent event) {

        log.info(
                "Received Kafka event for notification ID: {}",
                event.notificationId()
        );

        notificationDeliveryService.sendNotification(
                event.notificationId()
        );
    }
}