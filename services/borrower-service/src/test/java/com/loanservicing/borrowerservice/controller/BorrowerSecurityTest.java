package com.loanservicing.borrowerservice.controller;

import com.loanservicing.borrowerservice.config.SecurityConfig;
import com.loanservicing.borrowerservice.dto.CreateBorrowerRequest;
import com.loanservicing.borrowerservice.internal.BorrowerService;
import com.loanservicing.borrowerservice.security.JwtAuthenticationFilter;
import com.loanservicing.borrowerservice.security.JwtService;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.mockito.Mockito.*;

import static org.springframework.security.test.web.servlet.setup
        .SecurityMockMvcConfigurers.springSecurity;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.status;

@SpringJUnitWebConfig(BorrowerSecurityTest.Config.class)
class BorrowerSecurityTest {

    // Load required Spring configurations

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({
            SecurityConfig.class,
            JwtAuthenticationFilter.class,
            BorrowerController.class
    })
    static class Config {
    }

    // Mock JWT validation

    @MockitoBean
    JwtService jwtService;

    // Mock business logic

    @MockitoBean
    BorrowerService borrowerService;

    private MockMvc mvc;

    @BeforeEach
    void setUp(WebApplicationContext context) {

        mvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    // Common request builder

    private MockHttpServletRequestBuilder request() {

        return post("/api/v1/borrowers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "firstName": "Rahul",
                            "lastName": "Patil",
                            "email": "rahul@example.com",
                            "password": "test-only",
                            "tinType": "SSN",
                            "tin": "000-00-1234"
                        }
                        """);
    }

    // Simulate JWT claims for different roles

    private MockHttpServletRequestBuilder asRole(
            String role) {

        Claims claims = mock(Claims.class);

        when(claims.getSubject())
                .thenReturn("tester@example.com");

        when(claims.get("role", String.class))
                .thenReturn(role);

        when(jwtService.validateAndExtractClaims("test-token"))
                .thenReturn(claims);

        return request()
                .header(
                        "Authorization",
                        "Bearer test-token"
                );
    }

    // Test Case 1 - Missing JWT token

    @Test
    void missingTokenReturns401() throws Exception {

        mvc.perform(request())
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(jwtService, borrowerService);
    }

    // Test Case 2 - Invalid JWT token

    @Test
    void invalidTokenReturns401() throws Exception {

        when(jwtService.validateAndExtractClaims("bad-token"))
                .thenThrow(new JwtException("Invalid token"));

        mvc.perform(
                        request()
                                .header(
                                        "Authorization",
                                        "Bearer bad-token"
                                )
                )
                .andExpect(status().isUnauthorized());

        verify(jwtService)
                .validateAndExtractClaims("bad-token");

        verifyNoInteractions(borrowerService);
    }

    // Test Case 3 - Borrower role

    @Test
    void borrowerReturns403() throws Exception {

        mvc.perform(asRole("BORROWER"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(borrowerService);
    }

    // Test Case 4 - CSR role

    @Test
    void csrReturns403() throws Exception {

        mvc.perform(asRole("CSR"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(borrowerService);
    }

    // Test Case 5 - Admin role

    @Test
    void adminReturns201() throws Exception {

        mvc.perform(asRole("ADMIN"))
                .andExpect(status().isCreated());

        verify(borrowerService)
                .createBorrower(any(CreateBorrowerRequest.class));
    }
}