package com.loanservicing.borrowerservice.internal;

import com.loanservicing.borrowerservice.borrower.TinType;
import com.loanservicing.borrowerservice.client.AuthServiceClient;
import com.loanservicing.borrowerservice.dto.CreateBorrowerRequest;
import com.loanservicing.borrowerservice.exception.DuplicateResourceException;
import com.loanservicing.borrowerservice.dto.BorrowerResponse;
import com.loanservicing.borrowerservice.dto.CreateBorrowerUserRequest;
import com.loanservicing.borrowerservice.dto.CreateBorrowerUserResponse;

import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BorrowerServiceTest {

    @Mock
    private BorrowerRepository borrowerRepository;

    @Mock
    private AuthServiceClient authServiceClient;

    private BorrowerService borrowerService;

    @BeforeEach
    void setUp() {

        borrowerService = new BorrowerService(
                borrowerRepository,
                authServiceClient,
                "test-api-key"
        );
    }

    private CreateBorrowerRequest borrowerRequest(
            String email,
            Boolean lateNotices,
            Boolean receipts) {

        return new CreateBorrowerRequest(
                "Rahul",
                "Patil",
                email,
                "test-only",
                "2025550148",
                "100 Test Street",
                "Chicago",
                "IL",
                "60601",
                TinType.SSN,
                "000-00-1234",
                lateNotices,
                receipts
        );
    }

    @Test
    void duplicateEmailStopsCreationBeforeAuthOrSave() {

        // Arrange
        CreateBorrowerRequest request =
                new CreateBorrowerRequest(
                        "Rahul",
                        "Patil",
                        "  Rahul.Patil@Example.com  ",
                        "test-only",
                        "2025550148",
                        "100 Test Street",
                        "Chicago",
                        "IL",
                        "60601",
                        TinType.SSN,
                        "000-00-0000",
                        true,
                        true
                );

        String email = "rahul.patil@example.com";

        when(borrowerRepository.existsByEmailIgnoreCase(email))
                .thenReturn(true);

        // Act
        DuplicateResourceException error = assertThrows(
                DuplicateResourceException.class,
                () -> borrowerService.createBorrower(request)
        );

        // Assert
        assertEquals(
                "A borrower profile already exists for this email",
                error.getMessage()
        );

        verify(borrowerRepository)
                .existsByEmailIgnoreCase(email);

        verifyNoInteractions(authServiceClient);

        verify(borrowerRepository, never()).save(any());
    }

    @Test
    void shouldCreateBorrowerSuccessfully() {

        // 1. Arrange - Prepare test data

        String email = "rahul.patil@example.com";

        CreateBorrowerRequest request =
                new CreateBorrowerRequest(
                        "Rahul",
                        "Patil",
                        "Rahul.Patil@Example.com",
                        "test-only",
                        "2025550148",
                        "100 Test Street",
                        "Chicago",
                        "IL",
                        "60601",
                        TinType.SSN,
                        "000-00-1234",
                        null,
                        null
                );

        // 2. Prepare Auth Service request

        CreateBorrowerUserRequest authRequest =
                new CreateBorrowerUserRequest(
                        email,
                        request.password()
                );

        // 3. Prepare mock Auth Service response

        CreateBorrowerUserResponse authResponse =
                new CreateBorrowerUserResponse(
                        101L,
                        email,
                        "BORROWER"
                );

        // 4. Mock duplicate email check

        when(borrowerRepository.existsByEmailIgnoreCase(email))
                .thenReturn(false);

        // 5. Mock Auth Service API call

        when(authServiceClient.createBorrowerUser(
                "test-api-key",
                authRequest
        )).thenReturn(authResponse);

        // 6. Mock database save operation

        when(borrowerRepository.save(any(Borrower.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // 7. Act - Execute actual business logic

        BorrowerResponse response =
                borrowerService.createBorrower(request);

        // 8. Verify repository email check

        verify(borrowerRepository)
                .existsByEmailIgnoreCase(email);

        // 9. Verify Auth Service invocation

        verify(authServiceClient)
                .createBorrowerUser("test-api-key", authRequest);

        // 10. Capture borrower object passed to save()

        ArgumentCaptor<Borrower> captor =
                ArgumentCaptor.forClass(Borrower.class);

        verify(borrowerRepository)
                .save(captor.capture());

        Borrower borrower = captor.getValue();

        // 11. Verify borrower entity

        assertEquals(101L, borrower.getUserId());
        assertEquals(email, borrower.getEmail());

        // 12. Verify API response

        assertNotNull(response);

        assertEquals(101L, response.userId());

        assertEquals(email, response.email());

        assertEquals("***-**-1234", response.maskedTin());

        assertTrue(response.sendLateNotices());

        assertTrue(response.sendPaymentReceipts());
    }

    @Test
    void shouldThrowExceptionWhenAuthServiceReturnsNull() {

        // Arrange
        String email = "rahul.patil@example.com";

        CreateBorrowerRequest request =
                new CreateBorrowerRequest(
                        "Rahul",
                        "Patil",
                        email,
                        "test-only",
                        "2025550148",
                        "100 Test Street",
                        "Chicago",
                        "IL",
                        "60601",
                        TinType.SSN,
                        "000-00-1234",
                        true,
                        true
                );

        when(borrowerRepository.existsByEmailIgnoreCase(email))
                .thenReturn(false);

        when(authServiceClient.createBorrowerUser(
                eq("test-api-key"),
                any(CreateBorrowerUserRequest.class)
        )).thenReturn(null);

        // Act
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> borrowerService.createBorrower(request)
        );

        // Assert
        assertEquals(
                "Auth Service did not return a valid user ID",
                exception.getMessage()
        );

        verify(borrowerRepository)
                .existsByEmailIgnoreCase(email);

        verify(authServiceClient)
                .createBorrowerUser(
                        eq("test-api-key"),
                        any(CreateBorrowerUserRequest.class)
                );

        verify(borrowerRepository, never())
                .save(any(Borrower.class));
    }

    @Test
    void shouldRejectAuthResponseWithNullUserId() {

        // Arrange
        String email = "rahul.patil@example.com";

        CreateBorrowerRequest request =
                borrowerRequest(email, true, true);

        CreateBorrowerUserRequest authRequest =
                new CreateBorrowerUserRequest(
                        email,
                        request.password()
                );

        CreateBorrowerUserResponse authResponse =
                new CreateBorrowerUserResponse(
                        null,
                        email,
                        "BORROWER"
                );

        when(borrowerRepository.existsByEmailIgnoreCase(email))
                .thenReturn(false);

        when(authServiceClient.createBorrowerUser(
                "test-api-key",
                authRequest
        )).thenReturn(authResponse);

        // Act
        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> borrowerService.createBorrower(request)
        );

        // Assert
        assertEquals(
                "Auth Service did not return a valid user ID",
                error.getMessage()
        );

        verify(authServiceClient)
                .createBorrowerUser(
                        "test-api-key",
                        authRequest
                );

        verify(borrowerRepository, never())
                .save(any(Borrower.class));
    }
}