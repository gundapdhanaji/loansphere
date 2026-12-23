package com.loanservicing.authservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendOtp(String recipient, String otp, String purpose) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(recipient);
        message.setSubject("Loan Servicing Management - Verification OTP");
        message.setText(
                "Your OTP for " + purpose + " is: " + otp
                        + "\n\nThis OTP expires in 5 minutes. "
                        + "Do not share it with anyone."
        );

        mailSender.send(message);
    }
}
