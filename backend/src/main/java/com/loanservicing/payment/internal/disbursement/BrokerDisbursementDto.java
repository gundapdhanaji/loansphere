package com.loanservicing.payment.internal.disbursement;
import java.math.BigDecimal;
import java.time.LocalDate;
public record BrokerDisbursementDto(Long id,Long loanId,Long paymentId,Long brokerId,BigDecimal skimAmount,
    BigDecimal lateFeeAmount,BigDecimal totalAmount,DisbursementStatus status,LocalDate disbursedDate,String note) {
    static BrokerDisbursementDto from(BrokerDisbursement d){return new BrokerDisbursementDto(d.getId(),d.getLoanId(),d.getPaymentId(),d.getBrokerId(),d.getSkimAmount(),d.getLateFeeAmount(),d.getTotalAmount(),d.getStatus(),d.getDisbursedDate(),d.getNote());}
}
