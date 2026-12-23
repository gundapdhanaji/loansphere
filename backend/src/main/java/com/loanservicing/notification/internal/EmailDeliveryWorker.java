package com.loanservicing.notification.internal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import java.time.Instant;
@Service @RequiredArgsConstructor
class EmailDeliveryWorker {
    private final EmailRecordRepository records; private final NotificationSender sender;
    @Value("${app.email.mode:log}") private String mode;
    @Transactional(propagation=Propagation.REQUIRES_NEW)
    public void deliver(Long id){
        var e=records.lock(id).orElse(null); if(e==null || !(e.getStatus().equals("PENDING")||e.getStatus().equals("RETRY")) || e.getNextAttemptAt().isAfter(Instant.now()))return;
        e.setAttempts(e.getAttempts()+1);
        try {sender.send(e.getRecipient(),e.getSubject(),e.getBody());e.setStatus(mode.equals("smtp")?"SENT":"SIMULATED");e.setSentAt(Instant.now());e.setLastError(null);}
        catch(RuntimeException ex){e.setLastError(ex.getClass().getSimpleName());e.setStatus(e.getAttempts()>=5?"FAILED":"RETRY");e.setNextAttemptAt(Instant.now().plusSeconds(30L*e.getAttempts()));}
    }
}
