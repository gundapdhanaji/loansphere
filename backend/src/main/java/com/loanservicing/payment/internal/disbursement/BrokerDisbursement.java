package com.loanservicing.payment.internal.disbursement;
import com.loanservicing.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Entity @Table(name="broker_disbursements",schema="payment") @Getter @Setter @NoArgsConstructor
public class BrokerDisbursement extends BaseEntity {
    @Column(nullable=false) private Long paymentId;
    @Column(nullable=false) private Long loanId;
    @Column(nullable=false) private Long brokerId;
    @Column(nullable=false,precision=15,scale=2) private BigDecimal skimAmount;
    @Column(nullable=false,precision=15,scale=2) private BigDecimal lateFeeAmount;
    @Column(nullable=false,precision=15,scale=2) private BigDecimal totalAmount;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=12) private DisbursementStatus status=DisbursementStatus.PENDING;
    private LocalDate disbursedDate;
    private String achReference;
    private String note;
}
