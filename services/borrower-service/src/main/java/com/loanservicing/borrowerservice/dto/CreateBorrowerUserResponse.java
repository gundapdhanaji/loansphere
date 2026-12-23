package com.loanservicing.borrowerservice.dto;

public record CreateBorrowerUserResponse(
        Long userId,
        String email,
        String role
) {}