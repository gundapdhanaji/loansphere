package com.loanservicing.borrowerservice.internal;

import com.loanservicing.borrowerservice.borrower.AccountType;
import com.loanservicing.borrowerservice.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A borrower's bank account used for ACH debits (auto-pay). */
@Entity
@Table(name = "borrower_bank_accounts", schema = "borrower")
@Getter
@Setter
@NoArgsConstructor
public class BankAccount extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "borrower_id")
    private Borrower borrower;

    @Column(nullable = false, length = 100)
    private String bankName;

    @Column(nullable = false, length = 150)
    private String accountHolderName;

    @Column(nullable = false, length = 9)
    private String routingNumber;

    // Would be encrypted in production.
    @Column(nullable = false, length = 17)
    private String accountNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AccountType accountType;

    /** Soft delete: old payments still point to this account, so we never hard-delete it. */
    private boolean active = true;
}
