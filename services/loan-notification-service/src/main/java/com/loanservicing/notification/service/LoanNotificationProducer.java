package com.loanservicing.notification.service;

import com.loanservicing.notification.event.LoanNotificationEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.util.concurrent.CompletableFuture;
import org.springframework.kafka.support.SendResult;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class LoanNotificationProducer {

    private static final String TOPIC =
            "loan-notification-events";

    private final KafkaTemplate<String, LoanNotificationEvent>
            kafkaTemplate;

    public void publishNotification(LoanNotificationEvent event) {

        kafkaTemplate.send(
                TOPIC,
                event.notificationId().toString(),
                event
        ).whenComplete((result, exception) -> {
            if (exception != null) {
                log.error(
                        "Failed to publish notification ID: {}",
                        event.notificationId(),
                        exception
                );
            } else {
                log.info(
                        "Notification event published. ID: {}",
                        event.notificationId()
                );
            }
        });
    }

    public CompletableFuture<SendResult<String, LoanNotificationEvent>> sendNotification(
            LoanNotificationEvent event) {

        return kafkaTemplate.send(
                TOPIC,
                event.notificationId().toString(),
                event
        );
    }

}