package com.loanservicing.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.loanservicing.notification.domain.OutboxEvent;
import com.loanservicing.notification.event.LoanNotificationEvent;
import com.loanservicing.notification.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final LoanNotificationProducer notificationProducer;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {

        List<OutboxEvent> events =
                outboxEventRepository
                        .findTop50ByStatusOrderByCreatedAtAsc("PENDING");

        for (OutboxEvent event : events) {
            publishEvent(event);
        }
    }

    private void publishEvent(OutboxEvent event) {

        try {
            LoanNotificationEvent notificationEvent =
                    objectMapper.treeToValue(
                            event.getPayload(),
                            LoanNotificationEvent.class);

            SendResult<String, LoanNotificationEvent> result =
                    notificationProducer
                            .sendNotification(notificationEvent)
                            .get(10, TimeUnit.SECONDS);

            markPublished(event.getId());

            log.info(
                    "Outbox event {} published to Kafka topic {} partition {}",
                    event.getId(),
                    result.getRecordMetadata().topic(),
                    result.getRecordMetadata().partition());

        } catch (Exception ex) {
            markFailed(event.getId(), ex.getMessage());

            log.error(
                    "Failed to publish outbox event ID: {}",
                    event.getId(),
                    ex);
        }
    }

    @Transactional
    public void markPublished(Long id) {
        OutboxEvent event = outboxEventRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Outbox event not found: " + id));

        event.setStatus("PUBLISHED");
        event.setPublishedAt(java.time.Instant.now());
        event.setLastError(null);

        outboxEventRepository.save(event);
    }

    @Transactional
    public void markFailed(Long id, String error) {
        OutboxEvent event = outboxEventRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Outbox event not found: " + id));

        event.setStatus("PENDING");
        event.setLastError(
                error != null ? error : "Unknown Kafka publishing error");

        outboxEventRepository.save(event);
    }
}