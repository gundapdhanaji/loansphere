package com.loanservicing.authservice.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication
        .UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority
        .SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

public class ServiceApiKeyFilter extends OncePerRequestFilter {

    private static final String REGISTRATION_PATH =
            "/api/v1/auth/borrowers";

    private final String configuredApiKey;

    public ServiceApiKeyFilter(
            @Value("${services.api-key}") String configuredApiKey) {
        this.configuredApiKey = configuredApiKey;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !HttpMethod.POST.matches(request.getMethod())
                || !REGISTRATION_PATH.equals(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String suppliedKey = request.getHeader("X-Service-Api-Key");

        boolean valid = suppliedKey != null
                && !configuredApiKey.isBlank()
                && MessageDigest.isEqual(
                configuredApiKey.getBytes(StandardCharsets.UTF_8),
                suppliedKey.getBytes(StandardCharsets.UTF_8));

        if (!valid) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid service credentials");
            return;
        }

        var authentication =
                new UsernamePasswordAuthenticationToken(
                        "borrower-service",
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_SERVICE")));

        SecurityContextHolder.getContext().setAuthentication(authentication);

        filterChain.doFilter(request, response);
    }
}
