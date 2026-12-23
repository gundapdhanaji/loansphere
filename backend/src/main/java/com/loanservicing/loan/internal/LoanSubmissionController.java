package com.loanservicing.loan.internal;
import com.loanservicing.loan.*;
import com.loanservicing.auth.CurrentUser;
import com.loanservicing.broker.BrokerApi;
import com.loanservicing.borrower.BorrowerApi;
import com.loanservicing.lender.LenderApi;
import com.loanservicing.common.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.*;
@RestController @RequestMapping("/api/v1/loan-submissions") @RequiredArgsConstructor
public class LoanSubmissionController {
    private final LoanSubmissionRepository submissions;
    private final BrokerApi brokers;
    private final LoanService loans;
    private final ObjectMapper mapper;
    private final BorrowerApi borrowers;
    private final LenderApi lenders;
    public record PartyOption(Long id, String name) {}
    public record SubmissionOptions(List<PartyOption> borrowers, List<PartyOption> lenders) {}

    /** Broker lookup: deliberately omit contact, tax and bank information. */
    @GetMapping("/options") @PreAuthorize("hasRole('BROKER')") @Transactional(readOnly=true)
    public SubmissionOptions options() {
        currentBroker();
        var order = Comparator.comparing(PartyOption::name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(PartyOption::id);
        return new SubmissionOptions(
                borrowers.findAll().stream().map(b -> new PartyOption(b.id(), b.fullName())).sorted(order).toList(),
                lenders.findAll().stream().map(l -> new PartyOption(l.id(), l.name())).sorted(order).toList());
    }

    public record SubmissionDto(Long id,Long brokerId,String status,Long loanId,Long reviewedBy,String reviewNote,LoanSubmissionRequest request) {}
    public record RejectRequest(String reason) {}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('BROKER')") @Transactional
    public SubmissionDto submit(@Valid @RequestBody LoanSubmissionRequest r) {
        Long brokerId=currentBroker();
        if (r.loan().loanNumber()!=null && !r.loan().loanNumber().isBlank())
            throw new BusinessException("Loan number is generated automatically at boarding");
        validateCollateral(r.loan());
        terms(brokerId,r);
        loans.validateOnboardingReferences(r.loan()); // validate IDs, rates, funding totals and dates before review
        LoanSubmission s=new LoanSubmission(); s.setBrokerId(brokerId);
        try {s.setPayload(mapper.writeValueAsString(r));} catch(JsonProcessingException e){throw new BusinessException("Invalid submission payload");}
        return dto(submissions.save(s));
    }
    @GetMapping @PreAuthorize("hasAnyRole('BROKER','ADMIN','CSR')") @Transactional(readOnly=true)
    public List<SubmissionDto> list() {
        var rows=CurrentUser.isStaff()?submissions.findAllByOrderByIdDesc():submissions.findByBrokerIdOrderByIdDesc(currentBroker());
        return rows.stream().map(this::dto).toList();
    }
    @PostMapping("/{id}/board") @PreAuthorize("hasRole('ADMIN')") @Transactional
    public SubmissionDto board(@PathVariable Long id) {
        LoanSubmission s=pending(id); LoanSubmissionRequest r=decode(s);
        validateCollateral(r.loan());
        LoanDto loan=loans.onboard(r.loan(),terms(s.getBrokerId(),r));
        s.setLoanId(loan.id()); s.setStatus("BOARDED"); s.setReviewedBy(CurrentUser.get().userId());
        return dto(s);
    }
    @PostMapping("/{id}/reject") @PreAuthorize("hasRole('ADMIN')") @Transactional
    public SubmissionDto reject(@PathVariable Long id,@RequestBody RejectRequest r) {
        if(r.reason()==null || r.reason().isBlank() || r.reason().length()>250) throw new BusinessException("Rejection reason required (max 250 characters)");
        LoanSubmission s=pending(id); s.setStatus("REJECTED"); s.setReviewNote(r.reason()); s.setReviewedBy(CurrentUser.get().userId()); return dto(s);
    }
    private void validateCollateral(CreateLoanRequest r) {
        if (r.properties()==null || r.properties().isEmpty()) throw new BusinessException("Collateral property is required");
        if (r.properties().stream().filter(CreateLoanRequest.PropertyRequest::primary).count()!=1)
            throw new BusinessException("Exactly one primary property is required");
        for(var p:r.properties()) {
            if(p.street()==null || p.street().isBlank() || p.city()==null || p.city().isBlank()
                || p.state()==null || p.state().isBlank() || p.zipCode()==null || p.zipCode().isBlank()
                || p.appraisedValue()==null || p.appraisedValue().signum()<=0)
                throw new BusinessException("Collateral address and positive appraisal value are required");
        }
    }
    private Long currentBroker(){return brokers.findByUserId(CurrentUser.get().userId()).orElseThrow(()->new NotFoundException("No broker profile")).id();}
    private LoanSubmission pending(Long id){var s=submissions.lockById(id).orElseThrow(()->NotFoundException.of("Submission",id)); if(!s.getStatus().equals("SUBMITTED")) throw new BusinessException("Submission already reviewed"); return s;}
    private BrokerTerms terms(Long id,LoanSubmissionRequest r){return new BrokerTerms(id,r.skimPercent(),r.lateFeePercent(),r.lenderLateFeePercent()).requireServicerOnlyFees();}
    private LoanSubmissionRequest decode(LoanSubmission s){try{return mapper.readValue(s.getPayload(),LoanSubmissionRequest.class);}catch(JsonProcessingException e){throw new IllegalStateException("Cannot read saved submission",e);}}
    private SubmissionDto dto(LoanSubmission s){return new SubmissionDto(s.getId(),s.getBrokerId(),s.getStatus(),s.getLoanId(),s.getReviewedBy(),s.getReviewNote(),decode(s));}
}
