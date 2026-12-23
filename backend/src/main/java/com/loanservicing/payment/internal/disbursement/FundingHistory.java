package com.loanservicing.payment.internal.disbursement;

import com.loanservicing.common.Money;
import com.loanservicing.payment.PaymentStatus;
import com.loanservicing.payment.internal.collection.Payment;
import java.math.BigDecimal;
import java.util.*;

final class FundingHistory {
    private FundingHistory() {}
    static Set<Long> postedIds(List<Payment> payments) {
        Set<Long> ids = new HashSet<>();
        for (Payment p : payments) if (p.getStatus() == PaymentStatus.POSTED) ids.add(p.getId());
        return ids;
    }
    static boolean active(LenderDisbursement d, Set<Long> posted) {
        return posted.contains(d.getPaymentId()) && d.getStatus() != DisbursementStatus.CANCELLED;
    }
    static BigDecimal principalApplied(List<LenderDisbursement> rows, Set<Long> posted, Long lenderId) {
        return rows.stream().filter(d -> lenderId.equals(d.getLenderId()) && active(d, posted))
                .map(LenderDisbursement::getPrincipalAmount).reduce(Money.ZERO, BigDecimal::add);
    }
}
