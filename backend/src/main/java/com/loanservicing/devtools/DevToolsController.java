package com.loanservicing.devtools;

import com.loanservicing.common.AppClock;
import com.loanservicing.common.Money;
import com.loanservicing.loan.ChargeStatus;
import com.loanservicing.loan.ChargeType;
import com.loanservicing.loan.LoanApi;
import com.loanservicing.loan.LoanDto;
import com.loanservicing.loan.LoanJobs;
import com.loanservicing.loan.LoanStatus;
import com.loanservicing.payment.PaymentJobs;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/** Local only: Admin time travel and servicing jobs. No real funds move. */
@Profile("local")
@RestController
@RequestMapping("/api/v1/dev")
@PreAuthorize("hasRole('ADMIN')")
public class DevToolsController {
    private final DailyServicingSimulation simulation;
    private final LoanJobs loanJobs;
    private final LoanApi loanApi;
    private final PaymentJobs paymentJobs;

    public DevToolsController(AppClock clock, LoanJobs loanJobs, PaymentJobs paymentJobs, LoanApi loanApi) {
        this.simulation = new DailyServicingSimulation(clock, loanJobs, paymentJobs);
        this.loanJobs = loanJobs;
        this.paymentJobs = paymentJobs;
        this.loanApi = loanApi;
    }

    public record LoanDay(Long loanId, String loanNumber, LoanStatus loanStatus, LocalDate nextDueDate,
                          LocalDate graceEnds, LocalDate lastPaymentDate, long daysPastDue, long graceDaysRemaining, String paymentState,
                          BigDecimal principalBalance, BigDecimal monthlyPi, BigDecimal totalDue, BigDecimal assessedLateFeesOutstanding,
                          BigDecimal allAssessedChargesOutstanding, BigDecimal pendingLateFee) {}
    public record ServicingDay(DailyServicingSimulation.ClockState clock, List<LoanDay> loans) {}

    @GetMapping("/clock")
    public synchronized DailyServicingSimulation.ClockState clock() { return simulation.state(); }

    @GetMapping("/servicing-day")
    public synchronized ServicingDay servicingDay() {
        var state = simulation.state();
        return new ServicingDay(state, loanApi.findForCurrentUser().stream().map(l -> loanDay(l, state.today())).toList());
    }

    private LoanDay loanDay(LoanDto loan, LocalDate today) {
        var due = loan.nextDueDate();
        var grace = due == null ? null : due.plusDays(loan.graceDays());
        String state = loan.status() == LoanStatus.PAID_OFF ? "PAID_OFF" : due == null ? "NO_DUE_DATE"
                : today.isBefore(due) ? "UPCOMING" : today.equals(due) ? "DUE_TODAY"
                : !today.isAfter(grace) ? "IN_GRACE" : "GRACE_EXPIRED";
        var late = loan.charges().stream().filter(c -> c.type() == ChargeType.LATE_FEE && c.status() == ChargeStatus.OPEN)
                .map(c -> c.balance()).reduce(Money.ZERO, BigDecimal::add);
        var quote = loanApi.getAmountDue(loan.id());
        var pending = Money.max(Money.ZERO, quote.unpaidCharges().subtract(loan.unpaidCharges()));
        return new LoanDay(loan.id(), loan.loanNumber(), loan.status(), due, grace, loan.lastPaymentDate(),
                loan.daysPastDue(), grace == null || loan.status() == LoanStatus.PAID_OFF ? 0 : Math.max(0, ChronoUnit.DAYS.between(today, grace)),
                state, loan.principalBalance(), loan.monthlyPiPayment(), quote.totalDue(), late, loan.unpaidCharges(), pending);
    }

    @PostMapping("/clock/next-day")
    public synchronized DailyServicingSimulation.DailyRun nextDay(@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate expectedToday) {
        return simulation.nextDay(expectedToday);
    }

    @PostMapping("/clock/advance")
    public synchronized DailyServicingSimulation.ClockState advance(@RequestParam long days) { return simulation.advance(days); }

    @PostMapping("/clock/reset")
    public synchronized DailyServicingSimulation.ClockState reset() { return simulation.reset(); }

    @PostMapping("/jobs/late-charges")
    public synchronized Map<String, Integer> lateCharges() { return Map.of("lateFeesAdded", loanJobs.assessLateCharges()); }

    @PostMapping("/jobs/defaults")
    public synchronized Map<String, Integer> defaults() { return Map.of("loansDefaulted", loanJobs.flagDefaults()); }

    @PostMapping("/jobs/ach-returns")
    public synchronized Map<String, Integer> achReturns() { return Map.of("paymentsReturned", paymentJobs.processAchReturns()); }

    @PostMapping("/jobs/disbursements")
    public synchronized Map<String, Integer> disbursements() {
        // Never pay out before processing known ACH returns, including in a manual run.
        int returned = paymentJobs.processAchReturns();
        var payouts = paymentJobs.runDisbursementsDetailed();
        return Map.of("paymentsReturned", returned, "lendersPaid", payouts.lendersPaid(), "brokersPaid", payouts.brokersPaid());
    }

    @PostMapping("/jobs/run-all")
    public synchronized DailyServicingSimulation.DailyRun runAll() { return simulation.runCurrentDay(); }
}
