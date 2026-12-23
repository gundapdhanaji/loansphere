package com.loanservicing.payment.internal.disbursement;

import com.loanservicing.auth.CurrentUser;
import com.loanservicing.common.Money;
import com.loanservicing.common.NotFoundException;
import com.loanservicing.lender.LenderApi;
import com.loanservicing.loan.*;
import com.loanservicing.payment.PaymentStatus;
import com.loanservicing.payment.internal.collection.Payment;
import com.loanservicing.payment.internal.collection.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

/** Reports use recorded payment allocations, not reconstructed historical estimates. */
@RestController
@RequestMapping("/api/v1/reports/loans/{loanId}")
@RequiredArgsConstructor
public class FinancialReportController {
    private final LoanApi loans;
    private final LenderApi lenders;
    private final PaymentRepository payments;
    private final LenderDisbursementRepository disbursements;
    private final BrokerDisbursementRepository brokerDisbursements;

    public record PaymentRow(Long paymentId, LocalDate installmentDueDate, LocalDate paymentDate,
            PaymentStatus status, BigDecimal totalPaid, BigDecimal principal, BigDecimal interest,
            BigDecimal lateFeePaid, BigDecimal otherCharges, BigDecimal escrow, LocalDate returnedDate) {}
    public record MonthlyHistory(String installmentMonth, long postedCount, long returnedCount,
            BigDecimal netCollected, BigDecimal netPrincipal, BigDecimal netInterest,
            BigDecimal netLateFees, BigDecimal netOtherCharges, BigDecimal netEscrow, BigDecimal returnedAmount,
            BigDecimal restatedOpeningPrincipal, BigDecimal restatedClosingPrincipal) {}
    public record ProjectedInstallment(LocalDate dueDate, LocalDate graceEndDate, BigDecimal openingPrincipal,
            BigDecimal principal, BigDecimal interest, BigDecimal escrow, BigDecimal payment, BigDecimal closingPrincipal) {}
    public record RepaymentReport(Long loanId, String loanNumber, LoanStatus status,
            BigDecimal originalPrincipal, BigDecimal outstandingPrincipal, BigDecimal principalRepaid,
            BigDecimal netPaymentPrincipal, BigDecimal principalReconciliationDifference, BigDecimal openCharges,
            BigDecimal monthlyPi, LocalDate nextDueDate, BigDecimal currentAmountDue,
            BigDecimal estimatedPayoff, List<PaymentRow> paymentHistory, List<MonthlyHistory> monthlyHistory,
            List<ProjectedInstallment> projectedRemainingSchedule, BigDecimal projectedBalanceAtMaturity) {}
    public record LenderPaymentRow(Long paymentId, LocalDate installmentDueDate, LocalDate paymentDate,
            PaymentStatus paymentStatus, DisbursementDto disbursement) {}
    public record LenderMonthlyHistory(String installmentMonth, BigDecimal principalApplied, BigDecimal interestEntitlement,
            BigDecimal historicalLateFeeEntitlement, BigDecimal restatedRemainingPrincipal) {}
    public record LenderBalance(Long lenderId, BigDecimal fundedPrincipal, BigDecimal appliedPrincipal,
            BigDecimal remainingPrincipal, BigDecimal interestEntitlement, BigDecimal historicalLateFeeEntitlement,
            BigDecimal netPendingPayout, BigDecimal netPaidPayout, List<LenderPaymentRow> history,
            List<LenderMonthlyHistory> monthlyHistory) {}
    public record LenderReport(Long loanId, List<LenderBalance> lenders, BigDecimal reconciliationDifference) {}
    public record ServicerReport(Long loanId, BigDecimal netCollected, BigDecimal principalApplied,
            BigDecimal interestCollected, BigDecimal lateFeesCollected, BigDecimal otherChargesCollected,
            BigDecimal escrowCollected, BigDecimal lenderInterestEntitlement, BigDecimal brokerSkimEntitlement,
            BigDecimal historicalLenderLateFees, BigDecimal historicalBrokerLateFees,
            BigDecimal servicerInterestSpread, BigDecimal servicerLateFees,
            BigDecimal collectionReconciliationDifference, String lateFeePolicy) {}

    @GetMapping("/repayment")
    @PreAuthorize("hasAnyRole('ADMIN','CSR','BORROWER')")
    @Transactional(readOnly=true, isolation=Isolation.REPEATABLE_READ)
    public RepaymentReport repayment(@PathVariable Long loanId) {
        LoanDto loan = loans.getForCurrentUser(loanId);
        var history = payments.findByLoanIdOrderByIdDesc(loanId);
        var lateIds = lateIds(loan);
        var rows = history.stream().sorted(Comparator.comparing(Payment::getDueDateBefore,
                Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(Payment::getId))
                .map(p -> row(p, lateIds)).toList();
        BigDecimal repaid = loan.originalBalance().subtract(loan.principalBalance());
        BigDecimal netPrincipal = rows.stream().filter(p -> p.status()==PaymentStatus.POSTED)
                .map(PaymentRow::principal).reduce(Money.ZERO, BigDecimal::add);
        var due = loans.getAmountDue(loanId);
        var projection = ScheduleProjection.project(loan.principalBalance(), loan.noteRate(), loan.monthlyPiPayment(),
                loan.reservePayment(), loan.impoundPayment(), loan.nextDueDate(), loan.maturityDate(), loan.graceDays());
        var schedule = projection.stream().map(p -> new ProjectedInstallment(p.dueDate(), p.graceEndDate(), p.opening(),
                p.principal(), p.interest(), p.escrow(), p.payment(), p.closing())).toList();
        BigDecimal end = schedule.isEmpty() ? loan.principalBalance() : schedule.getLast().closingPrincipal();
        return new RepaymentReport(loanId,loan.loanNumber(),loan.status(),loan.originalBalance(),loan.principalBalance(),
                repaid,netPrincipal,repaid.subtract(netPrincipal),loan.unpaidCharges(),loan.monthlyPiPayment(),loan.nextDueDate(),
                due.totalDue(),due.payoffAmount(),rows,monthly(rows,loan.originalBalance()),schedule,end);
    }

    @GetMapping("/lenders")
    @PreAuthorize("hasAnyRole('ADMIN','CSR','LENDER')")
    @Transactional(readOnly=true, isolation=Isolation.REPEATABLE_READ)
    public LenderReport lenderReport(@PathVariable Long loanId) {
        LoanDto loan = loans.getForCurrentUser(loanId);
        Long ownId = CurrentUser.isStaff() ? null : lenders.findByUserId(CurrentUser.get().userId())
                .orElseThrow(() -> new NotFoundException("No lender profile for this user")).id();
        var history = payments.findByLoanIdOrderByIdDesc(loanId);
        var byPayment = history.stream().collect(Collectors.toMap(Payment::getId,p->p));
        var posted = FundingHistory.postedIds(history);
        var rows = disbursements.findByLoanIdOrderByIdAsc(loanId);
        Map<Long, BigDecimal> funding = new TreeMap<>();
        loan.fundings().forEach(f -> funding.merge(f.lenderId(),f.fundedAmount(),BigDecimal::add));
        List<LenderBalance> result = new ArrayList<>();
        for (var f : funding.entrySet()) {
            if (ownId != null && !ownId.equals(f.getKey())) continue;
            var own = rows.stream().filter(d -> f.getKey().equals(d.getLenderId())).toList();
            var active = own.stream().filter(d -> FundingHistory.active(d,posted)).toList();
            BigDecimal principal = FundingHistory.principalApplied(own,posted,f.getKey());
            BigDecimal interest = active.stream().map(LenderDisbursement::getInterestAmount).reduce(Money.ZERO,BigDecimal::add);
            BigDecimal late = active.stream().map(d->Money.of(d.getLateFeeAmount())).reduce(Money.ZERO,BigDecimal::add);
            BigDecimal pending = payoutTotal(own,DisbursementStatus.PENDING);
            BigDecimal paid = payoutTotal(own,DisbursementStatus.PAID);
            var monthly = own.stream().map(d -> {
                Payment p = byPayment.get(d.getPaymentId());
                return new LenderPaymentRow(d.getPaymentId(),p==null?null:p.getDueDateBefore(),p==null?null:p.getPaymentDate(),
                        p==null?null:p.getStatus(),DisbursementDto.from(d));
            }).toList();
            result.add(new LenderBalance(f.getKey(),f.getValue(),principal,f.getValue().subtract(principal),interest,late,pending,paid,monthly,lenderMonthly(own,byPayment,posted,f.getValue())));
        }
        // Do not disclose other lenders' balances or aggregate discrepancies to a lender.
        BigDecimal difference = ownId==null ? loan.principalBalance().subtract(result.stream()
                .map(LenderBalance::remainingPrincipal).reduce(Money.ZERO,BigDecimal::add)) : null;
        return new LenderReport(loanId,List.copyOf(result),difference);
    }

    @GetMapping("/servicer")
    @PreAuthorize("hasAnyRole('ADMIN','CSR')")
    @Transactional(readOnly=true, isolation=Isolation.REPEATABLE_READ)
    public ServicerReport servicer(@PathVariable Long loanId) {
        LoanDto loan=loans.getForCurrentUser(loanId);
        var history=payments.findByLoanIdOrderByIdDesc(loanId);
        var posted=FundingHistory.postedIds(history);
        var lateIds=lateIds(loan);
        var rows=history.stream().filter(p->p.getStatus()==PaymentStatus.POSTED).map(p->row(p,lateIds)).toList();
        BigDecimal collected=sum(rows,PaymentRow::totalPaid), principal=sum(rows,PaymentRow::principal),
                interest=sum(rows,PaymentRow::interest), late=sum(rows,PaymentRow::lateFeePaid),
                other=sum(rows,PaymentRow::otherCharges), escrow=sum(rows,PaymentRow::escrow);
        var lenderRows=disbursements.findByLoanIdOrderByIdAsc(loanId).stream().filter(d->FundingHistory.active(d,posted)).toList();
        var brokerRows=brokerDisbursements.findByLoanIdOrderByIdAsc(loanId).stream()
                .filter(d->posted.contains(d.getPaymentId()) && d.getStatus()!=DisbursementStatus.CANCELLED).toList();
        BigDecimal lenderInterest=sum(lenderRows,LenderDisbursement::getInterestAmount),
                lenderLate=sum(lenderRows,d->Money.of(d.getLateFeeAmount())),
                brokerSkim=sum(brokerRows,BrokerDisbursement::getSkimAmount), brokerLate=sum(brokerRows,BrokerDisbursement::getLateFeeAmount);
        return new ServicerReport(loanId,collected,principal,interest,late,other,escrow,lenderInterest,brokerSkim,lenderLate,brokerLate,
                interest.subtract(lenderInterest).subtract(brokerSkim),late.subtract(lenderLate).subtract(brokerLate),
                collected.subtract(principal.add(interest).add(late).add(other).add(escrow)),"SERVICER_ONLY_FOR_NEW_PAYMENTS");
    }
    private static List<MonthlyHistory> monthly(List<PaymentRow> rows, BigDecimal original) {
        // Group by installment due month, not payment date. Restated balances exclude
        // all currently returned payments, so these are not immutable as-of snapshots.
        var groups=rows.stream().collect(Collectors.groupingBy(r -> month(r.installmentDueDate()),
                TreeMap::new, Collectors.toList()));
        List<MonthlyHistory> result = new ArrayList<>();
        BigDecimal balance=original;
        for (var e : groups.entrySet()) {
            var posted=e.getValue().stream().filter(r->r.status()==PaymentStatus.POSTED).toList();
            var returned=e.getValue().stream().filter(r->r.status()==PaymentStatus.RETURNED).toList();
            BigDecimal principal=sum(posted,PaymentRow::principal), closing=balance.subtract(principal);
            result.add(new MonthlyHistory(e.getKey(),posted.size(),returned.size(),sum(posted,PaymentRow::totalPaid),
                    principal,sum(posted,PaymentRow::interest),sum(posted,PaymentRow::lateFeePaid),
                    sum(posted,PaymentRow::otherCharges),sum(posted,PaymentRow::escrow),sum(returned,PaymentRow::totalPaid),
                    balance,closing));
            balance=closing;
        }
        return List.copyOf(result);
    }
    private static String month(LocalDate due) {
        return due==null ? "UNASSIGNED" : YearMonth.from(due).toString();
    }
    private static List<LenderMonthlyHistory> lenderMonthly(List<LenderDisbursement> rows, Map<Long,Payment> byPayment,
            Set<Long> posted, BigDecimal original) {
        var groups=rows.stream().collect(Collectors.groupingBy(d -> {
            Payment p=byPayment.get(d.getPaymentId());
            return month(p==null?null:p.getDueDateBefore());
        }, TreeMap::new, Collectors.toList()));
        var result=new ArrayList<LenderMonthlyHistory>();
        BigDecimal balance=original;
        for(var e:groups.entrySet()) {
            var active=e.getValue().stream().filter(d->FundingHistory.active(d,posted)).toList();
            BigDecimal principal=sum(active,LenderDisbursement::getPrincipalAmount);
            balance=balance.subtract(principal);
            result.add(new LenderMonthlyHistory(e.getKey(),principal,sum(active,LenderDisbursement::getInterestAmount),
                    sum(active,d->Money.of(d.getLateFeeAmount())),balance));
        }
        return List.copyOf(result);
    }
    private static Set<Long> lateIds(LoanDto loan) {
        return loan.charges().stream().filter(c->c.type()==ChargeType.LATE_FEE).map(ChargeDto::id).collect(Collectors.toSet());
    }
    private static PaymentRow row(Payment p,Set<Long> lateIds) {
        BigDecimal late=p.getChargeLines().stream().filter(c->lateIds.contains(c.getChargeId()))
                .map(c->c.getAmount()).reduce(Money.ZERO,BigDecimal::add);
        return new PaymentRow(p.getId(),p.getDueDateBefore(),p.getPaymentDate(),p.getStatus(),p.getAmount(),
                p.getPrincipalPaid().add(p.getExtraPrincipalPaid()),p.getInterestPaid(),late,p.getChargesPaid().subtract(late),
                p.getReservePaid().add(p.getImpoundPaid()),p.getReturnedDate());
    }
    private static BigDecimal payoutTotal(List<LenderDisbursement> rows,DisbursementStatus status) {
        return rows.stream().filter(d->d.getStatus()==status).map(LenderDisbursement::getTotalAmount).reduce(Money.ZERO,BigDecimal::add);
    }
    private static <T> BigDecimal sum(List<T> rows,java.util.function.Function<T,BigDecimal> f) {
        return rows.stream().map(f).reduce(Money.ZERO,BigDecimal::add);
    }
}
