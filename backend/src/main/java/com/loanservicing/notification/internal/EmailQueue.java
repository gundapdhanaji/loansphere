package com.loanservicing.notification.internal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
@Service @RequiredArgsConstructor
class EmailQueue {
    private final EmailRecordRepository records;
    @Transactional(propagation=Propagation.MANDATORY)
    public void enqueue(String eventKey,Long loanId,Long paymentId,String recipient,String subject,String body) {
        if(eventKey!=null && records.existsByEventKey(eventKey))return;
        EmailRecord e=new EmailRecord(); e.setEventKey(eventKey);e.setLoanId(loanId);e.setPaymentId(paymentId);e.setRecipient(recipient); e.setSubject(subject); e.setBody(body); records.save(e);
    }
}
