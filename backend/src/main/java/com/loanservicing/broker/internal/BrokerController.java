package com.loanservicing.broker.internal;
import com.loanservicing.broker.*;
import com.loanservicing.auth.CurrentUser;
import com.loanservicing.common.NotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.List;
@RestController @RequestMapping("/api/v1/brokers") @RequiredArgsConstructor
public class BrokerController {
    private final BrokerApi brokers;
    @PostMapping @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('ADMIN')")
    public BrokerDto create(@Valid @RequestBody CreateBrokerRequest request) { return brokers.create(request); }
    @GetMapping @PreAuthorize("hasAnyRole('ADMIN','CSR')") public List<BrokerDto> all() {return brokers.findAll();}
    @GetMapping("/me") @PreAuthorize("hasRole('BROKER')") public BrokerDto me() {
        return brokers.findByUserId(CurrentUser.get().userId()).orElseThrow(()->new NotFoundException("No broker profile"));
    }
}
