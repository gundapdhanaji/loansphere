package com.loanservicing.devtools;

import com.loanservicing.common.AppClock;
import com.loanservicing.common.BusinessException;
import com.loanservicing.loan.LoanJobs;
import com.loanservicing.payment.PaymentJobs;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Local, single-process simulation. Each step opens the next date and runs the nightly pipeline. */
public final class DailyServicingSimulation {
    private final AppClock clock;
    private final LoanJobs loans;
    private final PaymentJobs payments;
    private final List<DailyRun> history = new ArrayList<>();
    private boolean retryRequired;

    public DailyServicingSimulation(AppClock clock, LoanJobs loans, PaymentJobs payments) {
        this.clock = clock;
        this.loans = loans;
        this.payments = payments;
    }

    public record DailyRun(LocalDate today, int paymentsReturned, int lateFeesAdded,
                           int loansDefaulted, int lendersPaid, int brokersPaid) {}
    public record ClockState(LocalDate today, long offsetDays, boolean retryRequired,
                             List<DailyRun> history) {}

    public synchronized ClockState state() {
        return new ClockState(LocalDate.now(clock), clock.offsetDays(), retryRequired, List.copyOf(history));
    }

    public synchronized DailyRun nextDay(LocalDate expectedToday) {
        if (!LocalDate.now(clock).equals(expectedToday)) {
            throw new BusinessException("Simulation date changed. Refresh before advancing again.");
        }
        if (retryRequired) {
            throw new BusinessException("The previous nightly run failed. Retry the current day first.");
        }
        clock.advanceDays(1);
        return runCurrentDay();
    }

    /** No date change. Successful previous steps remain committed; retry is safe for normal local flows. */
    public synchronized DailyRun runCurrentDay() {
        retryRequired = true;
        int returned = payments.processAchReturns();
        int fees = loans.assessLateCharges();
        int defaults = loans.flagDefaults();
        var payout = payments.runDisbursementsDetailed();
        DailyRun result = new DailyRun(LocalDate.now(clock), returned, fees, defaults,
                payout.lendersPaid(), payout.brokersPaid());
        history.add(0, result);
        if (history.size() > 90) history.removeLast();
        retryRequired = false;
        return result;
    }

    /** Compatibility endpoint; never skip intermediate nightly jobs. */
    public synchronized ClockState advance(long days) {
        if (days < 1 || days > 90) throw new BusinessException("Advance must be between 1 and 90 days.");
        for (long i = 0; i < days; i++) nextDay(LocalDate.now(clock));
        return state();
    }

    public synchronized ClockState reset() {
        if (clock.offsetDays() != 0 || retryRequired || !history.isEmpty()) {
            throw new BusinessException("Clock reset cannot undo financial records. Use a fresh disposable database instead.");
        }
        clock.reset();
        return state();
    }
}
