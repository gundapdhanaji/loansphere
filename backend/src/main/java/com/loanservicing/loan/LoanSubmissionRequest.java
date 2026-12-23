package com.loanservicing.loan;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
public record LoanSubmissionRequest(@NotNull @Valid CreateLoanRequest loan, BigDecimal skimPercent,
    BigDecimal lateFeePercent, BigDecimal lenderLateFeePercent) {}
