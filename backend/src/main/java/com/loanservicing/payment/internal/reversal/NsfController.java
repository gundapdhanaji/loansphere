package com.loanservicing.payment.internal.reversal;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class NsfController {
    private final NsfCaseRepository nsfCaseRepository;

    @GetMapping("/nsf-cases")
    @PreAuthorize("hasAnyRole('ADMIN','CSR')")
    @Transactional(readOnly = true)
    public List<NsfCaseDto> nsfCases() {
        return nsfCaseRepository.findAllByOrderByIdDesc().stream().map(NsfCaseDto::from).toList();
    }
}
