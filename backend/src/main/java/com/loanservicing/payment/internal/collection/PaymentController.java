package com.loanservicing.payment.internal.collection;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * All payment-module URLs start with /api/v1/payments, /api/v1/disbursements or /api/v1/nsf-cases.
 * Keeping each module's URLs under its own prefix makes the API gateway routing easy later.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    /**
     * React: axios.post("/api/v1/payments", {loanId, bankAccountId, amount},
     *                   {headers: {"Idempotency-Key": crypto.randomUUID()}})
     */
    @PostMapping("/payments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('BORROWER')")
    public PaymentDto makePayment(@Valid @RequestBody MakePaymentRequest request,
                                  @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey) {
        return paymentService.makePayment(request, idempotencyKey);
    }

    /** Payment history of one loan: GET /api/v1/payments?loanId=1 */
    @GetMapping("/payments")
    public List<PaymentDto> byLoan(@RequestParam Long loanId) {
        return paymentService.findByLoan(loanId);
    }

    @GetMapping("/payments/{id}")
    public PaymentDto get(@PathVariable Long id) {
        return paymentService.get(id);
    }

}
