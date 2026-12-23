package com.loanservicing.notification.internal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
@RestController @RequestMapping("/api/v1/reports/email-records") @RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','CSR')")
class EmailRecordController {
    private final EmailRecordRepository records;
    public record Row(Long id,Long loanId,Long paymentId,String recipient,String subject,String status,int attempts,Instant createdAt,Instant sentAt,String lastError){}
    @GetMapping public Page<Row> list(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="25") int size){
        return records.findAll(PageRequest.of(Math.max(0,page),Math.max(1,Math.min(100,size)),Sort.by(Sort.Direction.DESC,"id")))
            .map(e->new Row(e.getId(),e.getLoanId(),e.getPaymentId(),e.getRecipient(),e.getSubject(),e.getStatus(),e.getAttempts(),e.getCreatedAt(),e.getSentAt(),e.getLastError()));
    }
}
