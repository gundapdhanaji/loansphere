package com.loanservicing.payment.internal.disbursement;
import com.loanservicing.common.Money;
import com.loanservicing.loan.BrokerTerms;
import com.loanservicing.loan.FundingShare;
import java.math.*;
import java.util.*;
/** Allocation of actually collected amounts, never fees merely assessed. */
public final class BrokerAllocationCalculator {
    private BrokerAllocationCalculator() {}
    public record Allocation(BigDecimal skim, BigDecimal brokerLateFee, List<BigDecimal> lenderLateFees) {}
    public static Allocation allocate(BigDecimal interest, BigDecimal lenderInterest, BigDecimal lateFee,
                                      BrokerTerms terms, List<FundingShare> shares) {
        BigDecimal spread=Money.max(Money.ZERO,interest.subtract(lenderInterest));
        BigDecimal skim=percent(spread,terms.skimPercent());
        // All newly collected late fees belong to the servicer. Legacy percentages
        // are retained in the database for audit, not used for new allocations.
        return new Allocation(skim, Money.ZERO,
                Collections.nCopies(shares.size(), Money.ZERO));
    }
    private static BigDecimal percent(BigDecimal value,BigDecimal pct){return Money.of(value.multiply(pct).movePointLeft(2));}
}
