package com.loanservicing.notification.repository;
import com.loanservicing.notification.domain.NotificationDelivery;
import com.loanservicing.notification.domain.NotificationStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface NotificationDeliveryRepository
        extends JpaRepository<NotificationDelivery, Long> {

    List<NotificationDelivery> findByEventId(UUID eventId);

    List<NotificationDelivery> findByStatus(NotificationStatus status);

    List<NotificationDelivery> findByRecipient(String recipient);

    @Query("""
        SELECT n FROM NotificationDelivery n
        WHERE n.status = :status
          AND n.attempts < :maxAttempts
        ORDER BY n.id ASC
        """)
    List<NotificationDelivery> findRetryableNotifications(
            @Param("status") NotificationStatus status,
            @Param("maxAttempts") int maxAttempts);
}