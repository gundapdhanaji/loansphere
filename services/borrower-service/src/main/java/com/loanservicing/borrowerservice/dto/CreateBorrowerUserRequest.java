package com.loanservicing.borrowerservice.dto;

public record CreateBorrowerUserRequest(
        String email,
        String password
) {}