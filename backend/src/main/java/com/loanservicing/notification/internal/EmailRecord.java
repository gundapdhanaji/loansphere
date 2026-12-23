package com.loanservicing.notification.internal;
import com.loanservicing.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
@Entity @Table(name="email_records",schema="notification") @Getter @Setter
class EmailRecord extends BaseEntity {
    @Column(unique=true,length=100) private String eventKey;
    private Long loanId;
    private Long paymentId;
    @Column(nullable=false,length=254) private String recipient;
    @Column(nullable=false,length=250) private String subject;
    @Column(nullable=false,columnDefinition="text") private String body;
    @Column(nullable=false,length=20) private String status="PENDING";
    private int attempts;
    @Column(nullable=false) private Instant nextAttemptAt=Instant.now();
    private Instant sentAt;
    @Column(length=200) private String lastError;
}
