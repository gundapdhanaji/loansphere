
package com.loanservicing.borrowerservice.internal;

import com.loanservicing.borrowerservice.borrower.TinType;
import com.loanservicing.borrowerservice.client.AuthServiceClient;
import com.loanservicing.borrowerservice.dto.BorrowerResponse;
import com.loanservicing.borrowerservice.dto.CreateBorrowerRequest;
import com.loanservicing.borrowerservice.dto.CreateBorrowerUserRequest;
import com.loanservicing.borrowerservice.dto.CreateBorrowerUserResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class BorrowerService {

    private final BorrowerRepository borrowerRepository;
    private final AuthServiceClient authServiceClient;
    private final String serviceApiKey;

    public BorrowerService(
            BorrowerRepository borrowerRepository,
            AuthServiceClient authServiceClient,
            @Value("${services.auth.api-key}") String serviceApiKey) {

        this.borrowerRepository = borrowerRepository;
        this.authServiceClient = authServiceClient;
        this.serviceApiKey = serviceApiKey;
    }

    public BorrowerResponse createBorrower(CreateBorrowerRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        // 1. Check for an existing borrower profile.
//        if (borrowerRepository.existsByEmailIgnoreCase(email)) {
//            throw new ResponseStatusException(
//                    HttpStatus.CONFLICT,
//                    "A borrower profile already exists for this email"
//            );
//        }

        // 2. Ask Auth Service to create the login account.
        boolean borrowerExists =
                borrowerRepository.existsByEmailIgnoreCase(email);

        System.out.println("Borrower exists = " + borrowerExists);

        if (borrowerExists) {

            System.out.println("Throwing 409 Conflict");

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A borrower profile already exists for this email"
            );
        }
        CreateBorrowerUserRequest authRequest =
                new CreateBorrowerUserRequest(
                        email,
                        request.password()
                );

        CreateBorrowerUserResponse authResponse =
                authServiceClient.createBorrowerUser(
                        serviceApiKey,
                        authRequest
                );

        if (authResponse == null || authResponse.userId() == null) {
            throw new IllegalStateException(
                    "Auth Service did not return a valid user ID"
            );
        }

        // 3. Build the borrower profile.
        Borrower borrower = new Borrower();

        borrower.setUserId(authResponse.userId());
        borrower.setFirstName(request.firstName().trim());
        borrower.setLastName(request.lastName().trim());
        borrower.setEmail(email);
        borrower.setPhone(request.phone());
        borrower.setStreet(request.street());
        borrower.setCity(request.city());
        borrower.setState(request.state());
        borrower.setZipCode(request.zipCode());
        borrower.setTinType(request.tinType());
        borrower.setTin(request.tin().trim());

        // Preserve the existing default preference behavior.
        borrower.setSendLateNotices(
                request.sendLateNotices() == null
                        || request.sendLateNotices()
        );

        borrower.setSendPaymentReceipts(
                request.sendPaymentReceipts() == null
                        || request.sendPaymentReceipts()
        );

        // 4. Save the profile in the Borrower Service database.
        Borrower savedBorrower = borrowerRepository.save(borrower);

        // 5. Return a response without the password or full TIN.
        return toResponse(savedBorrower);
    }

    private BorrowerResponse toResponse(Borrower borrower) {
        return new BorrowerResponse(
                borrower.getId(),
                borrower.getUserId(),
                borrower.getFirstName(),
                borrower.getLastName(),
                borrower.getFullName(),
                borrower.getEmail(),
                borrower.getPhone(),
                borrower.getStreet(),
                borrower.getCity(),
                borrower.getState(),
                borrower.getZipCode(),
                borrower.getTinType(),
                maskTin(borrower.getTinType(), borrower.getTin()),
                borrower.isSendLateNotices(),
                borrower.isSendPaymentReceipts()
        );
    }

    private String maskTin(TinType tinType, String tin) {

        if (tin == null || tin.isBlank()) {
            return null;
        }

        // Mask every character except the last four digits.
        String digits = tin.replaceAll("\\D", "");

        if (digits.length() < 4) {
            return "*".repeat(tin.length());
        }

        String lastFour = digits.substring(digits.length() - 4);

        if (tinType == TinType.SSN) {
            return "***-**-" + lastFour;
        }

        if (tinType == TinType.EIN) {
            return "**-***" + lastFour;
        }

        return "******" + lastFour;
    }
}
