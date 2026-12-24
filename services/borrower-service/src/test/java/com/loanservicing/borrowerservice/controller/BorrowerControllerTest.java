package com.loanservicing.borrowerservice.controller;

import com.loanservicing.borrowerservice.borrower.TinType;
import com.loanservicing.borrowerservice.dto.BorrowerResponse;
import com.loanservicing.borrowerservice.dto.CreateBorrowerRequest;
import com.loanservicing.borrowerservice.exception.DuplicateResourceException;
import com.loanservicing.borrowerservice.exception.GlobalExceptionHandler;
import com.loanservicing.borrowerservice.internal.BorrowerService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class BorrowerControllerTest {

    private static final String URL = "/api/v1/borrowers";

    private static final String BODY = """
            {
                "firstName": "Rahul",
                "lastName": "Patil",
                "email": "rahul@example.com",
                "password": "test-only",
                "tinType": "SSN",
                "tin": "000-00-1234"
            }
            """;

    @Mock
    private BorrowerService borrowerService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new BorrowerController(borrowerService)
                )
                .setControllerAdvice(
                        new GlobalExceptionHandler()
                )
                .build();
    }

    // Test Case 1 - Duplicate borrower email

    @Test
    void duplicateEmailReturns409() throws Exception {

        // Arrange
        String message =
                "A borrower profile already exists for this email";

        when(borrowerService.createBorrower(
                any(CreateBorrowerRequest.class)
        )).thenThrow(
                new DuplicateResourceException(message)
        );

        // Act and Assert
        mockMvc.perform(
                        post(URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(BODY)
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value(message))
                .andExpect(jsonPath("$.path").value(URL))
                .andExpect(jsonPath("$.validationErrors").isEmpty());
    }

    // Test Case 2 - Invalid email validation

    @Test
    void invalidEmailReturns400() throws Exception {

        // Arrange
        String invalidBody = BODY.replace(
                "rahul@example.com",
                "invalid-email"
        );

        // Act and Assert
        mockMvc.perform(
                        post(URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Request validation failed"))
                .andExpect(jsonPath("$.validationErrors.email")
                        .isNotEmpty());

        verifyNoInteractions(borrowerService);
    }

    // Test Case 3 - Successful borrower creation

    @Test
    void validRequestReturns201() throws Exception {

        // Arrange
        BorrowerResponse result = new BorrowerResponse(
                1L,
                101L,
                "Rahul",
                "Patil",
                "Rahul Patil",
                "rahul@example.com",
                null,
                null,
                null,
                null,
                null,
                TinType.SSN,
                "***-**-1234",
                true,
                true
        );

        when(borrowerService.createBorrower(
                any(CreateBorrowerRequest.class)
        )).thenReturn(result);

        // Act and Assert
        mockMvc.perform(
                        post(URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(BODY)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(101))
                .andExpect(jsonPath("$.email")
                        .value("rahul@example.com"))
                .andExpect(jsonPath("$.maskedTin")
                        .value("***-**-1234"))
                .andExpect(jsonPath("$.password")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.tin")
                        .doesNotHaveJsonPath());
    }

    // Test Case 4 - Malformed JSON request

    @Test
    void malformedJsonReturns400() throws Exception {

        // Arrange - Missing closing curly bracket

        String malformedJson = "{\"firstName\":\"Rahul\"";

        // Act and Assert

        mockMvc.perform(
                        post(URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(malformedJson)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error")
                        .value("Bad Request"))
                .andExpect(jsonPath("$.message")
                        .value("Invalid request body"))
                .andExpect(jsonPath("$.path").value(URL))
                .andExpect(jsonPath("$.validationErrors").isMap())
                .andExpect(jsonPath("$.validationErrors").isEmpty());

        verifyNoInteractions(borrowerService);
    }
}