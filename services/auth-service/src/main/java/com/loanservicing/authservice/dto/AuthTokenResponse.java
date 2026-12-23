
package com.loanservicing.authservice.dto;

public record AuthTokenResponse(
        String token,
        Long userId,
        String email,
        String role,
        long expiresIn
) {}
