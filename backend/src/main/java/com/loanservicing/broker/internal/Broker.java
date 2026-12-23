package com.loanservicing.broker.internal;
import com.loanservicing.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
@Entity @Table(name="brokers",schema="broker") @Getter @Setter @NoArgsConstructor
public class Broker extends BaseEntity {
    @Column(nullable=false,unique=true) private Long userId;
    @Column(nullable=false) private String name;
    @Column(nullable=false) private String email;
    private String phone;
    @Column(nullable=false) private String routingNumber;
    @Column(nullable=false) private String accountNumber;
}
