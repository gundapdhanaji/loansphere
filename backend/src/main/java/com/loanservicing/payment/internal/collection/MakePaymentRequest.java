package com.loanservicing.payment.internal.collection;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;

/** React "Make a Payment": which loan, from which bank account, how much. */
public record MakePaymentRequest(
        @NotNull Long loanId,
        @NotNull Long bankAccountId,
        @NotNull @DecimalMin("0.01") @Digits(integer = 13, fraction = 2) BigDecimal amount) {
}
