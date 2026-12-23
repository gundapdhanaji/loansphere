package com.loanservicing.loan.internal;

import com.loanservicing.loan.AddChargeRequest;
import com.loanservicing.loan.AmountDueDto;
import com.loanservicing.loan.ChargeDto;
import com.loanservicing.loan.CreateLoanRequest;
import com.loanservicing.loan.LoanDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/loans")
@RequiredArgsConstructor
public class LoanController {

    private final LoanService loanService;

    /** Loan onboarding (admin) - all tabs in one request. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public LoanDto onboard(@Valid @RequestBody CreateLoanRequest request) {
        return loanService.onboard(request);
    }

    public record BrokerBoardRequest(@jakarta.validation.constraints.NotNull @Valid CreateLoanRequest loan,
        @jakarta.validation.constraints.NotNull com.loanservicing.loan.BrokerTerms brokerTerms) {}

    @PostMapping("/with-broker") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('ADMIN')")
    public LoanDto onboardWithBroker(@Valid @RequestBody BrokerBoardRequest r) {
        return loanService.onboard(r.loan(), r.brokerTerms());
    }

    /**
     * Admin/CSR: all loans. Lender: loans they funded (portfolio). Borrower: their own loans.
     * The same URL returns different data depending on who is logged in.
     */
    @GetMapping
    public List<LoanDto> myLoans() {
        return loanService.findForCurrentUser();
    }

    @GetMapping("/{id}")
    public LoanDto get(@PathVariable Long id) {
        return loanService.getForCurrentUser(id);
    }

    /** "Make a Payment" screen: minimum payment and payoff amount. */
    @GetMapping("/{id}/amount-due")
    public AmountDueDto amountDue(@PathVariable Long id) {
        loanService.getForCurrentUser(id); // access check
        return loanService.getAmountDue(id);
    }

    public record CollateralReport(Long loanId, String loanNumber, int lienPriority,
            java.math.BigDecimal appraisedValue, java.math.BigDecimal originalLtv,
            java.math.BigDecimal currentLtv, java.math.BigDecimal outstandingPrincipal,
            List<LoanDto.PropertyDto> properties, List<LoanDto.InsuranceDto> insurances) {}

    @GetMapping("/{id}/collateral-report")
    public CollateralReport collateral(@PathVariable Long id) {
        var l = loanService.getForCurrentUser(id);
        var value = l.properties().stream().map(LoanDto.PropertyDto::appraisedValue)
                .filter(java.util.Objects::nonNull).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        boolean complete = !l.properties().isEmpty() && l.properties().stream().allMatch(p -> p.appraisedValue()!=null && p.appraisedValue().signum()>0);
        var hundred = java.math.BigDecimal.valueOf(100);
        return new CollateralReport(id,l.loanNumber(),l.lienPriority(),value,
                complete ? l.originalBalance().multiply(hundred).divide(value,2,java.math.RoundingMode.HALF_UP):null,
                complete ? l.principalBalance().multiply(hundred).divide(value,2,java.math.RoundingMode.HALF_UP):null,
                l.principalBalance(),l.properties(),l.insurances());
    }

    @PostMapping("/{id}/properties")
    @PreAuthorize("hasRole('ADMIN')")
    public LoanDto addProperty(@PathVariable Long id, @Valid @RequestBody CreateLoanRequest.PropertyRequest request) {
        return loanService.addProperty(id, request);
    }

    @PostMapping("/{id}/insurances")
    @PreAuthorize("hasRole('ADMIN')")
    public LoanDto addInsurance(@PathVariable Long id, @Valid @RequestBody CreateLoanRequest.InsuranceRequest request) {
        return loanService.addInsurance(id, request);
    }

    @PostMapping("/{id}/charges")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','CSR')")
    public ChargeDto addCharge(@PathVariable Long id, @Valid @RequestBody AddChargeRequest request) {
        return loanService.addCharge(id, request.type(), request.amount(), request.description());
    }

    @PostMapping("/{id}/charges/{chargeId}/waive")
    @PreAuthorize("hasRole('ADMIN')")
    public ChargeDto waiveCharge(@PathVariable Long id, @PathVariable Long chargeId) {
        return loanService.waiveCharge(id, chargeId);
    }
}
