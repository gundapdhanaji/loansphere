
package com.loanservicing.authservice.controller;

import com.loanservicing.authservice.dto.AuthTokenResponse;
import com.loanservicing.authservice.dto.LoginRequest;
import com.loanservicing.authservice.dto.VerifyLoginOtpRequest;
import com.loanservicing.authservice.service.AuthService;
import com.loanservicing.authservice.dto.ForgotPasswordRequest;
import com.loanservicing.authservice.dto.ResetPasswordRequest;
import jakarta.validation.Valid;
import com.loanservicing.authservice.dto.CreateBorrowerUserRequest;
import com.loanservicing.authservice.dto.CreateBorrowerUserResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(
            @Valid @RequestBody LoginRequest request) {

        String message = authService.requestLoginOtp(request);

        return ResponseEntity.ok(Map.of("message", message));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<AuthTokenResponse> verifyOtp(
            @Valid @RequestBody VerifyLoginOtpRequest request) {

        AuthTokenResponse response =
                authService.verifyLoginOtp(request);

        return ResponseEntity.ok(response);
    }


    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, String>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        String message = authService.forgotPassword(request);
        return ResponseEntity.ok(Map.of("message", message));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        String message = authService.resetPassword(request);
        return ResponseEntity.ok(Map.of("message", message));
    }


    @PostMapping("/borrowers")
    public ResponseEntity<CreateBorrowerUserResponse> createBorrowerUser(
            @Valid @RequestBody CreateBorrowerUserRequest request) {

        CreateBorrowerUserResponse response =
                authService.createBorrowerUser(request);

        return ResponseEntity.status(
                        org.springframework.http.HttpStatus.CREATED)
                .body(response);
    }

}
