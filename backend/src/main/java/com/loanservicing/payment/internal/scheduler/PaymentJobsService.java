package com.loanservicing.payment.internal.scheduler;

import com.loanservicing.payment.internal.disbursement.DistributionService;
import com.loanservicing.payment.internal.gateway.AchGateway;
import com.loanservicing.payment.internal.reversal.NsfService;

import com.loanservicing.payment.PaymentJobs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * The payment module's nightly jobs.
 * Each returned payment is processed in its own transaction (NsfService.processReturn),
 * so one bad record does not undo all the others.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentJobsService implements PaymentJobs {

    private final AchGateway achGateway;
    private final NsfService nsfService;
    private final DistributionService distributionService;

    @Override
    public synchronized int processAchReturns() {
        int processed = 0;
        var returns = achGateway.fetchReturns();
        for (int i = 0; i < returns.size(); i++) {
            var r = returns.get(i);
            try {
                if (nsfService.processReturn(r.traceNumber(), r.returnCode(), r.reason())) processed++;
                achGateway.acknowledgeReturn(r);
            } catch (RuntimeException e) {
                // Preserve the failed return and the remaining queue; stop before paying out.
                log.error("Could not process ACH return {}", r.traceNumber(), e);
                throw e;
            }
        }
        log.info("ACH returns job: {} payments returned", processed);
        return processed;
    }

    @Override
    public int runDisbursements() {
        return runDisbursementsDetailed().lendersPaid();
    }

    @Override
    public PayoutRun runDisbursementsDetailed() {
        return distributionService.runDisbursements();
    }

    @Scheduled(cron = "${app.jobs.ach-returns-cron}")
    public void nightlyAchReturns() {
        processAchReturns();
    }

    @Scheduled(cron = "${app.jobs.disbursements-cron}")
    public void nightlyDisbursements() {
        processAchReturns();
        runDisbursements();
    }
}
