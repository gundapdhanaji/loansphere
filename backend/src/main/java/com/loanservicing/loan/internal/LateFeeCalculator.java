package com.loanservicing.loan.internal;

import com.loanservicing.common.Money;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Calculates a nonnegative late fee using the existing loan terms. */
public final class LateFeeCalculator {
    private LateFeeCalculator() {}

    /** The grace-end date is inclusive; fees become eligible the following day. */
    public static boolean isGraceExpired(LocalDate due, int graceDays, LocalDate today) {
        return due != null && today.isAfter(due.plusDays(graceDays));
    }

    public static BigDecimal calculate(BigDecimal monthlyPi, BigDecimal percent, BigDecimal minimum) {
        BigDecimal percentageFee = Money.of(monthlyPi.multiply(percent).divide(Money.HUNDRED));
        return Money.max(Money.ZERO, Money.max(percentageFee, Money.of(minimum)));
    }
}
