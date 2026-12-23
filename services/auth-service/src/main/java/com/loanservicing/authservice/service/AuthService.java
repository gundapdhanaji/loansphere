package com.loanservicing.authservice.service;

import com.loanservicing.authservice.dto.LoginRequest;
import com.loanservicing.authservice.entity.LoginOtpChallenge;
import com.loanservicing.authservice.entity.User;
import com.loanservicing.authservice.repository.LoginOtpChallengeRepository;
import com.loanservicing.authservice.repository.PasswordResetChallengeRepository;
import com.loanservicing.authservice.repository.UserRepository;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.loanservicing.authservice.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.loanservicing.authservice.dto.AuthTokenResponse;
import com.loanservicing.authservice.dto.VerifyLoginOtpRequest;
import com.loanservicing.authservice.dto.ForgotPasswordRequest;
import com.loanservicing.authservice.dto.ResetPasswordRequest;
import com.loanservicing.authservice.entity.PasswordResetChallenge;
import com.loanservicing.authservice.entity.Role;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.loanservicing.authservice.dto.CreateBorrowerUserRequest;
import com.loanservicing.authservice.dto.CreateBorrowerUserResponse;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final LoginOtpChallengeRepository loginOtpChallengeRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final JwtService jwtService;
    private final SecureRandom secureRandom = new SecureRandom();
    private final PasswordResetChallengeRepository passwordResetChallengeRepository;
    public AuthService(
            UserRepository userRepository,
            LoginOtpChallengeRepository loginOtpChallengeRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService, JwtService jwtService, PasswordResetChallengeRepository passwordResetChallengeRepository) {
        this.userRepository = userRepository;
        this.loginOtpChallengeRepository = loginOtpChallengeRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.jwtService = jwtService;
        this.passwordResetChallengeRepository = passwordResetChallengeRepository;
    }

    @Transactional
    public String requestLoginOtp(LoginRequest request) {

        User user = userRepository
                .findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() ->
                        new BadCredentialsException("Invalid email or password"));

        if (!user.isEnabled()
                || !passwordEncoder.matches(
                request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        // Invalidate earlier login OTP challenges.
        List<LoginOtpChallenge> oldChallenges =
                loginOtpChallengeRepository
                        .findByUser_IdAndConsumedFalseOrderByCreatedAtDesc(
                                user.getId());

        oldChallenges.forEach(challenge -> challenge.setConsumed(true));
        loginOtpChallengeRepository.saveAll(oldChallenges);

        // Generate a six-digit OTP.
        String otp = String.format("%06d", secureRandom.nextInt(1_000_000));

        LoginOtpChallenge challenge = new LoginOtpChallenge();
        challenge.setUser(user);
        challenge.setOtpHash(passwordEncoder.encode(otp));
        challenge.setExpiresAt(Instant.now().plus(5, ChronoUnit.MINUTES));
        challenge.setAttempts(0);
        challenge.setConsumed(false);

        loginOtpChallengeRepository.save(challenge);

        emailService.sendOtp(user.getEmail(), otp, "login");

        return "If your credentials are valid, a login OTP has been sent.";
    }


    @Transactional
    public AuthTokenResponse verifyLoginOtp(VerifyLoginOtpRequest request) {

        User user = userRepository
                .findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() ->
                        new BadCredentialsException("Invalid OTP"));

        List<LoginOtpChallenge> challenges =
                loginOtpChallengeRepository
                        .findByUser_IdAndConsumedFalseOrderByCreatedAtDesc(
                                user.getId());

        Instant now = Instant.now();

        for (LoginOtpChallenge challenge : challenges) {

            if (!challenge.getExpiresAt().isAfter(now)) {
                challenge.setConsumed(true);
                continue;
            }

            if (challenge.getAttempts() >= 5) {
                challenge.setConsumed(true);
                continue;
            }

            challenge.setAttempts(challenge.getAttempts() + 1);

            if (passwordEncoder.matches(
                    request.otp(), challenge.getOtpHash())) {

                challenge.setConsumed(true);
                loginOtpChallengeRepository.saveAll(challenges);

                String token = jwtService.generateToken(user);

                return new AuthTokenResponse(
                        token,
                        user.getId(),
                        user.getEmail(),
                        user.getRole().name(),
                        jwtService.getExpirationSeconds()
                );
            }
        }

        loginOtpChallengeRepository.saveAll(challenges);
        throw new BadCredentialsException("Invalid or expired OTP");
    }


    @Transactional
    public String forgotPassword(ForgotPasswordRequest request) {
        String email = request.email().trim();

        // Use the same response whether or not the account exists.
        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);

        if (user != null && user.isEnabled()) {
            List<PasswordResetChallenge> oldChallenges =
                    passwordResetChallengeRepository
                            .findByUser_IdAndConsumedFalseOrderByCreatedAtDesc(
                                    user.getId());

            oldChallenges.forEach(challenge -> challenge.setConsumed(true));
            passwordResetChallengeRepository.saveAll(oldChallenges);

            String otp = String.format(
                    "%06d", secureRandom.nextInt(1_000_000));

            PasswordResetChallenge challenge = new PasswordResetChallenge();
            challenge.setUser(user);
            challenge.setOtpHash(passwordEncoder.encode(otp));
            challenge.setExpiresAt(
                    Instant.now().plus(5, ChronoUnit.MINUTES));
            challenge.setAttempts(0);
            challenge.setConsumed(false);

            passwordResetChallengeRepository.save(challenge);

            emailService.sendOtp(user.getEmail(), otp, "password reset");
        }

        return "If an eligible account exists, a password reset OTP has been sent.";
    }

    @Transactional
    public String resetPassword(ResetPasswordRequest request) {
        User user = userRepository
                .findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() ->
                        new BadCredentialsException("Invalid or expired OTP"));

        if (!user.isEnabled()) {
            throw new BadCredentialsException("Invalid or expired OTP");
        }

        List<PasswordResetChallenge> challenges =
                passwordResetChallengeRepository
                        .findByUser_IdAndConsumedFalseOrderByCreatedAtDesc(
                                user.getId());

        Instant now = Instant.now();

        for (PasswordResetChallenge challenge : challenges) {
            if (!challenge.getExpiresAt().isAfter(now)
                    || challenge.getAttempts() >= 5) {
                challenge.setConsumed(true);
                continue;
            }

            challenge.setAttempts(challenge.getAttempts() + 1);

            if (passwordEncoder.matches(
                    request.otp(), challenge.getOtpHash())) {

                // Consume all outstanding reset challenges for this user.
                challenges.forEach(c -> c.setConsumed(true));
                passwordResetChallengeRepository.saveAll(challenges);

                user.setPasswordHash(
                        passwordEncoder.encode(request.newPassword()));
                userRepository.save(user);

                return "Password reset successfully. Please log in again.";
            }
        }

        passwordResetChallengeRepository.saveAll(challenges);
        throw new BadCredentialsException("Invalid or expired OTP");
    }


    @Transactional
    public CreateBorrowerUserResponse createBorrowerUser(
            CreateBorrowerUserRequest request) {

        String email = request.email().trim().toLowerCase(
                java.util.Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A user with this email already exists");
        }

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(
                passwordEncoder.encode(request.password()));
        user.setRole(Role.BORROWER);
        user.setEnabled(true);

        User savedUser = userRepository.save(user);

        return new CreateBorrowerUserResponse(
                savedUser.getId(),
                savedUser.getEmail(),
                savedUser.getRole().name());
    }
}
