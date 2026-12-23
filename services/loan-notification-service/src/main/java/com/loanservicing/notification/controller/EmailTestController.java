
package com.loanservicing.notification.controller;

import com.loanservicing.notification.service.EmailService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/test")
public class EmailTestController {

    private final EmailService emailService;

    public EmailTestController(EmailService emailService) {
        this.emailService = emailService;
    }

    @PostMapping("/email")
    public ResponseEntity<String> sendTestEmail(
            @RequestParam String to) {

        emailService.sendEmail(
                to,
                "Loan Notification Service - Test",
                "Mailpit SMTP integration is working successfully."
        );

        return ResponseEntity.ok("Email sent successfully");
    }
}
