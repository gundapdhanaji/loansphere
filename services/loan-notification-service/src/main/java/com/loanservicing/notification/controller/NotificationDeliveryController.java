package com.loanservicing.notification.controller;

import com.loanservicing.notification.domain.NotificationDelivery;
import com.loanservicing.notification.domain.NotificationStatus;
import com.loanservicing.notification.service.NotificationDeliveryService;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationDeliveryController {

    private final NotificationDeliveryService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NotificationDelivery create(
            @RequestParam @NotNull UUID eventId,
            @RequestParam @Email @NotBlank String recipient,
            @RequestParam @NotBlank String notificationType) {

        return service.createNotification(
                eventId, recipient, notificationType);
    }

    @GetMapping("/event/{eventId}")
    public List<NotificationDelivery> findByEventId(
            @PathVariable UUID eventId) {
        return service.findByEventId(eventId);
    }

    @GetMapping("/status/{status}")
    public List<NotificationDelivery> findByStatus(
            @PathVariable NotificationStatus status) {
        return service.findByStatus(status);
    }

    @PostMapping("/{id}/send")
    public NotificationDelivery sendNotification(@PathVariable Long id) {
        try {
            return service.sendNotification(id);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    ex.getMessage(),
                    ex
            );
        }
    }

    @PatchMapping("/{id}/sent")
    public NotificationDelivery markAsSent(@PathVariable Long id) {
        try {
            return service.markAsSent(id);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, ex.getMessage(), ex);
        }
    }

    @PatchMapping("/{id}/failed")
    public NotificationDelivery markAsFailed(
            @PathVariable Long id,
            @RequestParam String error) {
        try {
            return service.markAsFailed(id, error);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, ex.getMessage(), ex);
        }
    }


}
