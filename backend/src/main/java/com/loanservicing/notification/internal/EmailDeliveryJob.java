package com.loanservicing.notification.internal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.data.domain.PageRequest;
import java.time.Instant;
@Component @RequiredArgsConstructor
class EmailDeliveryJob {
    private final EmailRecordRepository records; private final EmailDeliveryWorker worker;
    @Scheduled(fixedDelayString="${app.email.poll-ms:5000}")
    public void run(){for(Long id:records.ready(Instant.now(),PageRequest.of(0,25)))worker.deliver(id);}
}
