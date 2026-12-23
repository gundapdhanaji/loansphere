package com.loanservicing.payment.internal.disbursement;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import com.loanservicing.auth.CurrentUser;
import com.loanservicing.common.NotFoundException;
import com.loanservicing.lender.LenderApi;
import com.loanservicing.lender.LenderDto;
import com.loanservicing.broker.BrokerApi;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class DisbursementController {
    private final LenderDisbursementRepository disbursementRepository;
    private final LenderApi lenderApi;
    private final BrokerDisbursementRepository brokerDisbursements;
    private final BrokerApi brokerApi;

    /** Lender: their own payouts. Admin/CSR: everyone's. */
    @GetMapping("/disbursements")
    @PreAuthorize("hasAnyRole('ADMIN','CSR','LENDER')")
    @Transactional(readOnly = true)
    public List<DisbursementDto> disbursements() {
        if (CurrentUser.isStaff()) {
            return disbursementRepository.findAllByOrderByIdDesc().stream().map(DisbursementDto::from).toList();
        }
        LenderDto lender = lenderApi.findByUserId(CurrentUser.get().userId())
                .orElseThrow(() -> new NotFoundException("No lender profile for this user"));
        return disbursementRepository.findByLenderIdOrderByIdDesc(lender.id()).stream()
                .map(DisbursementDto::from).toList();
    }

    @GetMapping("/broker-disbursements")
    @PreAuthorize("hasAnyRole('ADMIN','CSR','BROKER')") @Transactional(readOnly=true)
    public List<BrokerDisbursementDto> brokerDisbursements() {
        if(CurrentUser.isStaff()) return brokerDisbursements.findAllByOrderByIdDesc().stream().map(BrokerDisbursementDto::from).toList();
        var broker=brokerApi.findByUserId(CurrentUser.get().userId()).orElseThrow(()->new NotFoundException("No broker profile"));
        return brokerDisbursements.findByBrokerIdOrderByIdDesc(broker.id()).stream().map(BrokerDisbursementDto::from).toList();
    }

}
