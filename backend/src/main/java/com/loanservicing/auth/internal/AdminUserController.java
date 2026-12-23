package com.loanservicing.auth.internal;

import com.loanservicing.auth.AuthApi;
import com.loanservicing.auth.Role;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AuthApi authApi;

    @PostMapping("/csr")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> createCsr(
            @Valid @RequestBody CreateCsrRequest request) {

        if (authApi.emailExists(request.email())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists"
            );
        }

        authApi.createUser(
                request.email(),
                request.password(),
                Role.CSR
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of(
                        "message", "CSR created successfully",
                        "email", request.email(),
                        "role", "CSR"
                ));
    }
}