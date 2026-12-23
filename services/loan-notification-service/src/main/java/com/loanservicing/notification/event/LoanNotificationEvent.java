package com.loanservicing.notification.event;

public record LoanNotificationEvent(
        Long notificationId,
        String recipient,
        String subject,
        String message
) {
}