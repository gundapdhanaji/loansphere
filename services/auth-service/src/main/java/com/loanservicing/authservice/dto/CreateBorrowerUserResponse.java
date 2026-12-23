package com.loanservicing.authservice.dto;

public record CreateBorrowerUserResponse(
        Long userId,
        String email,
        String role
) {}
