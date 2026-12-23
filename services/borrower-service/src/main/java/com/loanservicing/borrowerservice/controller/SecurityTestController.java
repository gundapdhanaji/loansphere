package com.loanservicing.borrowerservice.controller;

import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/borrowers/me")
public class SecurityTestController {

    @GetMapping("/security-check")
    public Map<String, Object> securityCheck(
            Authentication authentication) {

        return Map.of(
                "authenticated", authentication.isAuthenticated(),
                "principal", authentication.getName(),
                "authorities", authentication.getAuthorities()
        );
    }
}