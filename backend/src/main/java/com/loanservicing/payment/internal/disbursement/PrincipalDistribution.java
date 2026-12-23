package com.loanservicing.payment.internal.disbursement;

import com.loanservicing.common.BusinessException;
import com.loanservicing.common.Money;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Allocate new principal against remaining funding balances, not original balances.
 * Cumulative rounding conserves cents and cannot overpay a lender. */
public final class PrincipalDistribution {
    private PrincipalDistribution() {}

    public static List<BigDecimal> allocate(BigDecimal principal, List<BigDecimal> remaining) {
        if (principal.signum() < 0 || remaining.isEmpty() || remaining.stream().anyMatch(v -> v.signum() < 0))
            throw new BusinessException("Invalid outstanding funding balances; reconcile the loan first");
        BigDecimal total = remaining.stream().reduce(Money.ZERO, BigDecimal::add);
        if (principal.compareTo(total) > 0) throw new BusinessException("Principal exceeds remaining funding");
        List<BigDecimal> result = new ArrayList<>();
        BigDecimal cumulative = Money.ZERO, previous = Money.ZERO;
        for (BigDecimal balance : remaining) {
            cumulative = cumulative.add(balance);
            BigDecimal target = total.signum() == 0 ? Money.ZERO :
                    principal.multiply(cumulative).divide(total, 2, RoundingMode.HALF_UP);
            BigDecimal allocation = target.subtract(previous);
            if (allocation.signum() < 0 || allocation.compareTo(balance) > 0)
                throw new BusinessException("Funding allocation exceeds remaining balance");
            result.add(allocation);
            previous = target;
        }
        return List.copyOf(result);
    }
}
