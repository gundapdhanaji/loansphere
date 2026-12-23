package com.loanservicing.loan;

import java.math.BigDecimal;

/**
 * One lender's slice of a loan.
 * share = fundedAmount / originalBalance (e.g. 0.60 for 60%).
 * The lender earns lenderRate; remaining interest is allocated according to the loan’s broker terms.
 */
public record FundingShare(
        Long lenderId,
        BigDecimal fundedAmount,
        BigDecimal share,
        BigDecimal lenderRate,
        BigDecimal noteRate) {
}
