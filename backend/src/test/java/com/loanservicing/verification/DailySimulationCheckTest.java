package com.loanservicing.verification;

import com.loanservicing.common.AppClock;
import com.loanservicing.common.BusinessException;
import com.loanservicing.devtools.DailyServicingSimulation;
import com.loanservicing.loan.LoanJobs;
import com.loanservicing.loan.internal.LateFeeCalculator;
import com.loanservicing.payment.PaymentJobs;
import java.time.*;
import java.util.*;

/** Pure Java check: no Spring/DB dependencies. Tests clock, job order and retry semantics. */
public class DailySimulationCheckTest {
    @org.junit.jupiter.api.Test
    void verify() { main(new String[0]); }

    static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
        System.out.println("PASS " + label);
    }
    static void rejects(Runnable r, String label) {
        try { r.run(); throw new AssertionError("accepted: " + label); }
        catch (BusinessException expected) { System.out.println("PASS " + label); }
    }
    public static void main(String[] args) {
        var clock = new AppClock(Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC));
        var order = new ArrayList<String>();
        var due = LocalDate.of(2026,12,1);
        var assessed = new HashSet<LocalDate>();
        var fail = new boolean[]{false};
        LoanJobs loans = new LoanJobs() {
            public int assessLateCharges() {
                order.add("fees");
                return LateFeeCalculator.isGraceExpired(due, 10, LocalDate.now(clock)) && assessed.add(due) ? 1 : 0;
            }
            public int flagDefaults() { order.add("defaults"); return 0; }
        };
        PaymentJobs payments = new PaymentJobs() {
            public int processAchReturns() { order.add("returns"); if (fail[0]) throw new BusinessException("test failure"); return 1; }
            public int runDisbursements() { return runDisbursementsDetailed().lendersPaid(); }
            public PayoutRun runDisbursementsDetailed() { order.add("payouts"); return new PayoutRun(2,1); }
        };
        var sim = new DailyServicingSimulation(clock, loans, payments);
        var first = sim.nextDay(due);
        check(first.today().equals(due.plusDays(1)), "next-day advances once");
        check(order.equals(List.of("returns","fees","defaults","payouts")), "nightly job order");
        check(first.lendersPaid()==2 && first.brokersPaid()==1, "separate payout counts");
        rejects(() -> sim.nextDay(due), "stale date rejected");
        rejects(() -> sim.advance(0), "zero day rejected");
        rejects(() -> sim.advance(-1), "negative day rejected");
        sim.advance(9);
        check(sim.state().today().equals(due.plusDays(10)) && sim.state().history().size()==10, "every intermediate day processed");
        check(assessed.isEmpty(), "no fee on final grace day (shared eligibility rule)");
        check(sim.nextDay(due.plusDays(10)).lateFeesAdded()==1, "fee on first post-grace date (shared eligibility rule)");
        check(sim.runCurrentDay().lateFeesAdded()==0, "same-date rerun does not advance or duplicate mock fee");
        fail[0]=true; order.clear();
        rejects(() -> sim.nextDay(due.plusDays(11)), "failed nightly step propagates");
        check(order.equals(List.of("returns")) && sim.state().retryRequired(), "failure stops before payouts");
        check(sim.state().today().equals(due.plusDays(12)), "failed job leaves date visible");
        rejects(() -> sim.nextDay(due.plusDays(12)), "next day blocked until retry");
        fail[0]=false; sim.runCurrentDay();
        check(!sim.state().retryRequired() && sim.state().today().equals(due.plusDays(12)), "retry same date clears blocker");
        rejects(sim::reset, "unsafe clock reset rejected");
    }
}
