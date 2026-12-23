package com.loanservicing.notification.internal;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
@Component @ConditionalOnProperty(name="app.email.mode",havingValue="smtp")
class SmtpNotificationSender implements NotificationSender {
    private final JavaMailSender mail; private final String from;
    SmtpNotificationSender(JavaMailSender mail,@Value("${app.email.from}") String from){this.mail=mail;this.from=from;}
    public void send(String recipient,String subject,String body){
        var message=new SimpleMailMessage();message.setFrom(from);message.setTo(recipient);message.setSubject(subject);message.setText(body);mail.send(message);
    }
}
