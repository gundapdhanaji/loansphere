package com.loanservicing.payment.internal.disbursement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
interface BrokerDisbursementRepository extends JpaRepository<BrokerDisbursement,Long> {
    List<BrokerDisbursement> findByPaymentId(Long paymentId);
    List<BrokerDisbursement> findByLoanIdOrderByIdAsc(Long loanId);
    List<BrokerDisbursement> findByStatus(DisbursementStatus status);
    List<BrokerDisbursement> findByBrokerIdOrderByIdDesc(Long brokerId);
    List<BrokerDisbursement> findAllByOrderByIdDesc();
}
