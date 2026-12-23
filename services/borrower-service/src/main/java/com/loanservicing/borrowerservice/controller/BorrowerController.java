package com.loanservicing.borrowerservice.controller;

import com.loanservicing.borrowerservice.dto.BorrowerResponse;
import com.loanservicing.borrowerservice.dto.CreateBorrowerRequest;
import com.loanservicing.borrowerservice.internal.BorrowerService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/borrowers")
public class BorrowerController {

    private final BorrowerService borrowerService;

    public BorrowerController(BorrowerService borrowerService) {
        this.borrowerService = borrowerService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public BorrowerResponse create(
            @Valid @RequestBody CreateBorrowerRequest request) {

        return borrowerService.createBorrower(request);
    }
}