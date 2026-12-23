package com.loanservicing.payment.internal.disbursement;

import com.loanservicing.common.Money;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Read-only projection, not a historical ledger or payoff quote. Same monthly interest convention as the old calculator. */
public final class ScheduleProjection {
    private ScheduleProjection() {}
    public record Row(LocalDate dueDate,LocalDate graceEndDate,BigDecimal opening,BigDecimal principal,
                      BigDecimal interest,BigDecimal escrow,BigDecimal payment,BigDecimal closing) {}
    public static List<Row> project(BigDecimal balance,BigDecimal noteRate,BigDecimal monthlyPi,
            BigDecimal reserve,BigDecimal impound,LocalDate nextDue,LocalDate maturity,int graceDays) {
        var result=new ArrayList<Row>();
        if(nextDue==null || maturity==null) return List.of();
        BigDecimal monthlyRate=noteRate.divide(Money.HUNDRED,MathContext.DECIMAL64).divide(Money.TWELVE,MathContext.DECIMAL64);
        BigDecimal escrow=Money.of(reserve).add(Money.of(impound));
        LocalDate due=nextDue;
        // Cap the report to avoid unbounded projections from malformed legacy terms.
        for(int i=0;i<600 && !due.isAfter(maturity) && balance.signum()>0;i++,due=due.plusMonths(1)) {
            BigDecimal interest=Money.of(balance.multiply(monthlyRate,MathContext.DECIMAL64));
            BigDecimal principal=Money.min(balance,Money.max(Money.ZERO,monthlyPi.subtract(interest)));
            BigDecimal closing=balance.subtract(principal);
            result.add(new Row(due,due.plusDays(graceDays),balance,principal,interest,escrow,
                    principal.add(interest).add(escrow),closing));
            balance=closing;
        }
        return List.copyOf(result);
    }
}
