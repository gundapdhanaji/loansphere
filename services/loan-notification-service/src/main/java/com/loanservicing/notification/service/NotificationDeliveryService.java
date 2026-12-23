package com.loanservicing.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.loanservicing.notification.domain.NotificationDelivery;
import com.loanservicing.notification.domain.NotificationStatus;
import com.loanservicing.notification.event.LoanNotificationEvent;
import com.loanservicing.notification.repository.NotificationDeliveryRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.loanservicing.notification.domain.OutboxEvent;
import com.loanservicing.notification.repository.OutboxEventRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationDeliveryService {

    private final NotificationDeliveryRepository repository;
    private final EmailService emailService;
    private final LoanNotificationProducer notificationProducer;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public NotificationDelivery createNotification(
            UUID eventId,
            String recipient,
            String notificationType) {

        // 1. Save the notification
        NotificationDelivery notification =
                new NotificationDelivery(
                        eventId,
                        recipient,
                        notificationType);

        NotificationDelivery saved =
                repository.save(notification);

        // 2. Create the Kafka event payload
        String subject =
                "Loan Payment Notification: " + notificationType;

        String message =
                "Dear Customer,\n\n"
                        + "This is a notification regarding your loan account.\n"
                        + "Notification Type: " + notificationType
                        + "\n\nThank you.";

        LoanNotificationEvent event =
                new LoanNotificationEvent(
                        saved.getId(),
                        recipient,
                        subject,
                        message);

        // 3. Convert the event into JSON
        JsonNode payload = objectMapper.valueToTree(event);

        // 4. Save the outbox event in the same transaction
        OutboxEvent outboxEvent =
                new OutboxEvent(
                        eventId,
                        "LOAN_NOTIFICATION",
                        payload);

        outboxEventRepository.save(outboxEvent);

        return saved;
    }


    @Transactional
    public NotificationDelivery sendNotification(Long id) {

        log.info("Starting notification send process for ID: {}", id);


        NotificationDelivery notification = getNotification(id);

// Prevent duplicate email delivery for already-sent notifications
        if (notification.getStatus() == NotificationStatus.SENT) {
            log.info(
                    "Notification ID {} is already SENT. Skipping duplicate processing.",
                    id
            );
            return notification;
        }

        notification.incrementAttempts();


        try {
            String subject = "Loan Payment Notification: "
                    + notification.getNotificationType();

            String body = "Dear Customer,\n\n"
                    + "This is a notification regarding your loan account.\n"
                    + "Notification Type: "
                    + notification.getNotificationType()
                    + "\n\nThank you.";

            log.info(
                    "Starting email send for notification ID: {}, recipient: {}",
                    id,
                    notification.getRecipient());

            emailService.sendEmail(
                    notification.getRecipient(),
                    subject,
                    body);

            log.info("Email send completed for notification ID: {}", id);

            notification.markSent();

        } catch (Exception ex) {
            log.error(
                    "Email sending failed for notification ID: {}",
                    id,
                    ex);

            notification.markFailed(
                    ex.getMessage() != null
                            ? ex.getMessage()
                            : "Unknown email sending error");
        }

        NotificationDelivery savedNotification =
                repository.save(notification);

        log.info(
                "Notification ID: {} finished with status: {}",
                id,
                savedNotification.getStatus());

        return savedNotification;
    }

    @Transactional(readOnly = true)
    public List<NotificationDelivery> findByEventId(UUID eventId) {
        return repository.findByEventId(eventId);
    }

    @Transactional(readOnly = true)
    public List<NotificationDelivery> findByStatus(
            NotificationStatus status) {
        return repository.findByStatus(status);
    }

    @Transactional
    public NotificationDelivery markAsSent(Long id) {
        NotificationDelivery notification = getNotification(id);
        notification.markSent();
        return repository.save(notification);
    }

    @Transactional
    public NotificationDelivery markAsFailed(Long id, String error) {
        NotificationDelivery notification = getNotification(id);
        notification.incrementAttempts();
        notification.markFailed(error);
        return repository.save(notification);
    }

    private NotificationDelivery getNotification(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Notification not found: " + id));
    }
}