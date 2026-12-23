package com.loanservicing.payment.internal.disbursement;

import com.loanservicing.payment.internal.collection.ChargeLine;
import com.loanservicing.payment.internal.collection.Payment;
import com.loanservicing.payment.internal.gateway.AchGateway;

import com.loanservicing.common.BankDetails;
import com.loanservicing.common.Money;
import com.loanservicing.lender.LenderApi;
import com.loanservicing.loan.LoanApi;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Records what each lender is owed from a payment, and pays lenders in the nightly run. */
@Slf4j
@Service
@RequiredArgsConstructor
public class DistributionService {

    private final LenderDisbursementRepository disbursementRepository;
    private final LoanApi loanApi;
    private final com.loanservicing.payment.internal.collection.PaymentRepository paymentRepository;
    private final BrokerDisbursementRepository brokerDisbursements;
    private final com.loanservicing.broker.BrokerApi brokerApi;
    private final LenderApi lenderApi;
    private final AchGateway achGateway;
    private final Clock clock;

    @Transactional
    public void distribute(Payment payment) {
        BigDecimal principal = payment.getPrincipalPaid().add(payment.getExtraPrincipalPaid());
        var shares = loanApi.getFundingShares(payment.getLoanId()).stream()
                .sorted(java.util.Comparator.comparing(com.loanservicing.loan.FundingShare::lenderId)).toList();
        var splits = DistributionCalculator.split(principal, payment.getInterestPaid(), shares);
        var loan = loanApi.get(payment.getLoanId());
        var posted = FundingHistory.postedIds(paymentRepository.findByLoanIdOrderByIdDesc(payment.getLoanId()));
        posted.remove(payment.getId()); // only payments preceding this allocation
        var previous = disbursementRepository.findByLoanIdOrderByIdAsc(payment.getLoanId());
        if (shares.stream().map(com.loanservicing.loan.FundingShare::lenderId).distinct().count() != shares.size())
            throw new com.loanservicing.common.BusinessException("Duplicate lender funding; reconcile the loan first");
        var remaining = shares.stream().map(f -> f.fundedAmount().subtract(
                FundingHistory.principalApplied(previous, posted, f.lenderId()))).toList();
        var totalRemaining = remaining.stream().reduce(Money.ZERO, BigDecimal::add);
        if (totalRemaining.compareTo(loan.principalBalance().add(principal)) != 0)
            throw new com.loanservicing.common.BusinessException("Lender and borrower principal do not reconcile");
        var principalParts = PrincipalDistribution.allocate(principal, remaining);
        var lateFeeIds = loan.charges().stream().filter(c -> c.type() == com.loanservicing.loan.ChargeType.LATE_FEE)
                .map(com.loanservicing.loan.ChargeDto::id).collect(Collectors.toSet());
        BigDecimal latePaid = payment.getChargeLines().stream().filter(c -> lateFeeIds.contains(c.getChargeId()))
                .map(ChargeLine::getAmount).reduce(Money.ZERO, BigDecimal::add);
        BigDecimal lenderInterest = splits.stream().map(DistributionCalculator.LenderSplit::interest).reduce(Money.ZERO,BigDecimal::add);
        var allocation = BrokerAllocationCalculator.allocate(payment.getInterestPaid(), lenderInterest, latePaid, loan.brokerTerms(), shares);
        for (int i=0;i<splits.size();i++) {
            var split=splits.get(i);
            LenderDisbursement d = new LenderDisbursement();
            d.setPaymentId(payment.getId());
            d.setLoanId(payment.getLoanId());
            d.setLenderId(split.lenderId());
            d.setPrincipalAmount(principalParts.get(i));
            d.setInterestAmount(split.interest());
            d.setLateFeeAmount(allocation.lenderLateFees().get(i));
            d.setTotalAmount(d.getPrincipalAmount().add(d.getInterestAmount()).add(d.getLateFeeAmount()));
            d.setNote("From payment #" + payment.getId());
            disbursementRepository.save(d);
        }
        if (loan.brokerTerms().brokerId()!=null && allocation.skim().add(allocation.brokerLateFee()).signum()>0) {
            BrokerDisbursement d=new BrokerDisbursement();
            d.setPaymentId(payment.getId()); d.setLoanId(payment.getLoanId()); d.setBrokerId(loan.brokerTerms().brokerId());
            d.setSkimAmount(allocation.skim()); d.setLateFeeAmount(allocation.brokerLateFee());
            d.setTotalAmount(d.getSkimAmount().add(d.getLateFeeAmount())); d.setNote("From payment #"+payment.getId());
            brokerDisbursements.save(d);
        }
    }

    /** The borrower's payment bounced: cancel what we haven't paid out, claw back what we have. */
    @Transactional
    public void reverse(Payment payment) {
        for (LenderDisbursement d : disbursementRepository.findByPaymentId(payment.getId())) {
            if (d.getStatus() == DisbursementStatus.PENDING) {
                d.setStatus(DisbursementStatus.CANCELLED);
                d.setNote(d.getNote() + " - cancelled, payment returned");
            } else if (d.getStatus() == DisbursementStatus.PAID) {
                LenderDisbursement clawback = new LenderDisbursement();
                clawback.setPaymentId(d.getPaymentId());
                clawback.setLoanId(d.getLoanId());
                clawback.setLenderId(d.getLenderId());
                clawback.setPrincipalAmount(d.getPrincipalAmount().negate());
                clawback.setInterestAmount(d.getInterestAmount().negate());
                clawback.setLateFeeAmount(Money.of(d.getLateFeeAmount()).negate());
                clawback.setTotalAmount(d.getTotalAmount().negate());
                clawback.setNote("Clawback: payment #" + payment.getId() + " was returned");
                disbursementRepository.save(clawback);
            }
        }
        for(var d:brokerDisbursements.findByPaymentId(payment.getId())) {
            if(d.getStatus()==DisbursementStatus.PENDING) { d.setStatus(DisbursementStatus.CANCELLED); d.setNote("Payment returned"); }
            else if(d.getStatus()==DisbursementStatus.PAID) {
                BrokerDisbursement c=new BrokerDisbursement();
                c.setPaymentId(d.getPaymentId()); c.setLoanId(d.getLoanId()); c.setBrokerId(d.getBrokerId());
                c.setSkimAmount(d.getSkimAmount().negate()); c.setLateFeeAmount(d.getLateFeeAmount().negate());
                c.setTotalAmount(d.getTotalAmount().negate()); c.setNote("Clawback: payment returned"); brokerDisbursements.save(c);
            }
        }
    }

    /**
     * Pays every lender the NET of their pending rows (positives minus clawbacks).
     * If a lender's net is zero or negative, their rows wait for the next run.
     */
    @Transactional
    public com.loanservicing.payment.PaymentJobs.PayoutRun runDisbursements() {
        LocalDate today = LocalDate.now(clock);
        Map<Long, List<LenderDisbursement>> byLender = disbursementRepository
                .findByStatus(DisbursementStatus.PENDING).stream()
                .collect(Collectors.groupingBy(LenderDisbursement::getLenderId));

        int lendersPaid = 0;
        for (var entry : byLender.entrySet()) {
            BigDecimal net = entry.getValue().stream().map(LenderDisbursement::getTotalAmount)
                    .reduce(Money.ZERO, BigDecimal::add);
            if (net.signum() <= 0) {
                continue;
            }
            BankDetails bank = lenderApi.getBankDetails(entry.getKey());
            AchGateway.AchResult result = achGateway.credit(bank, net, "Lender disbursement " + today);
            if (!result.accepted()) {
                log.warn("Disbursement to lender {} rejected: {}", entry.getKey(), result.rejectReason());
                continue;
            }
            for (LenderDisbursement d : entry.getValue()) {
                d.setStatus(DisbursementStatus.PAID);
                d.setDisbursedDate(today);
                d.setAchReference(result.traceNumber());
            }
            lendersPaid++;
        }
        int brokersPaid=0;
        var byBroker=brokerDisbursements.findByStatus(DisbursementStatus.PENDING).stream().collect(Collectors.groupingBy(BrokerDisbursement::getBrokerId));
        for(var entry:byBroker.entrySet()) {
            BigDecimal net=entry.getValue().stream().map(BrokerDisbursement::getTotalAmount).reduce(Money.ZERO,BigDecimal::add);
            if(net.signum()<=0) continue;
            var result=achGateway.credit(brokerApi.getBankDetails(entry.getKey()),net,"Broker disbursement "+today);
            if(!result.accepted()) continue;
            for(var d:entry.getValue()){d.setStatus(DisbursementStatus.PAID);d.setDisbursedDate(today);d.setAchReference(result.traceNumber());}
            brokersPaid++;
        }
        log.info("Disbursement run: {} lenders and {} brokers paid", lendersPaid, brokersPaid);
        return new com.loanservicing.payment.PaymentJobs.PayoutRun(lendersPaid, brokersPaid);
    }
}
