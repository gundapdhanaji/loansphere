package com.loanservicing.loan.internal;
import com.loanservicing.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
@Entity @Table(name="loan_submissions",schema="loan") @Getter @Setter @NoArgsConstructor
public class LoanSubmission extends BaseEntity {
    @Column(nullable=false) private Long brokerId;
    @Column(nullable=false,columnDefinition="text") private String payload;
    @Column(nullable=false) private String status="SUBMITTED";
    private Long loanId;
    private Long reviewedBy;
    private String reviewNote;
}
