package com.loanservicing.devtools;

import com.loanservicing.auth.AuthApi;
import com.loanservicing.auth.Role;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Slf4j
@Profile("local")
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        name = "app.seed-data.enabled",
        havingValue = "false",
        matchIfMissing = true
)
public class AdminDataInitializer implements CommandLineRunner {

    private final AuthApi authApi;

    private static final String ADMIN_EMAIL =
            "admin@loan.local";

    @org.springframework.beans.factory.annotation.Value("${LOAN_ADMIN_PASSWORD:}")
    private String adminPassword;

    @Override
    public void run(String... args) {

        if (authApi.emailExists(ADMIN_EMAIL)) {

            log.info("Admin account already exists - skipping");

            return;
        }

        if(adminPassword.isBlank()) throw new IllegalStateException("Set LOAN_ADMIN_PASSWORD for the first local startup");
        authApi.createUser(
                ADMIN_EMAIL,
                adminPassword,
                Role.ADMIN
        );

        log.info("Admin account created successfully: {}",
                ADMIN_EMAIL);
    }
}