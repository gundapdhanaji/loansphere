
package com.loanservicing.borrower.internal;

import com.loanservicing.auth.AuthApi;
import com.loanservicing.borrower.BorrowerApi;
import com.loanservicing.borrower.CreateBorrowerRequest;
import com.loanservicing.borrower.TinType;

import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/admin/borrowers")
@RequiredArgsConstructor
public class AdminBorrowerController {

    private final BorrowerApi borrowerApi;
    private final AuthApi authApi;
    private final Validator validator;

    // ==========================================
    // Validation Patterns
    // ==========================================

    private static final String US_PHONE_PATTERN =
            "^[2-9][0-9]{2}[2-9][0-9]{6}$";

    private static final String US_ZIP_PATTERN =
            "^[0-9]{5}$";

    private static final String US_STATE_PATTERN =
            "^(AL|AK|AZ|AR|CA|CO|CT|DE|FL|GA|HI|ID|IL|IN|IA|KS|KY|LA|ME|MD|MA|MI|MN|MS|MO|MT|NE|NV|NH|NJ|NM|NY|NC|ND|OH|OK|OR|PA|RI|SC|SD|TN|TX|UT|VT|VA|WA|WV|WI|WY|DC)$";

    private static final String SSN_PATTERN =
            "^(?:[0-9]{9}|[0-9]{3}-[0-9]{2}-[0-9]{4})$";

    private static final String EIN_PATTERN =
            "^(?:[0-9]{9}|[0-9]{2}-[0-9]{7})$";

    // ==========================================
    // Create Borrower REST API
    // ==========================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public CreatedBorrower create(
            @Valid @RequestBody Request request) {

        // Validate SSN or EIN
        validateTaxId(request.tinType(), request.taxId());

        // Check duplicate email
        if (authApi.emailExists(request.email())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists"
            );
        }

        // Create borrower command DTO
        var command = new CreateBorrowerRequest(
                request.firstName(),
                request.lastName(),
                request.email(),
                request.password(),
                request.phone(),
                request.street(),
                request.city(),
                request.state(),
                request.zipCode(),
                request.tinType(),
                request.taxId(),
                request.sendLateNotices(),
                request.sendPaymentReceipts()
        );

        // Validate existing borrower module DTO
        if (!validator.validate(command).isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Borrower details do not meet the existing module validation rules"
            );
        }

        // Execute borrower creation business logic
        var borrower = borrowerApi.create(command);

        // Return successful response
        return new CreatedBorrower(
                borrower.id(),
                request.email(),
                "BORROWER",
                "Borrower created successfully"
        );
    }

    // ==========================================
    // SSN / EIN Validation
    // ==========================================

    private void validateTaxId(
            TinType tinType,
            String taxId) {

        if (tinType == TinType.SSN &&
                !taxId.matches(SSN_PATTERN)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid SSN format. Expected XXX-XX-XXXX or 9 digits."
            );
        }

        if (tinType == TinType.EIN &&
                !taxId.matches(EIN_PATTERN)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid EIN format. Expected XX-XXXXXXX or 9 digits."
            );
        }
    }

    // ==========================================
    // Request DTO with Backend Validations
    // ==========================================

    public record Request(

            // First name
            @NotBlank(message = "First name is required")
            @Size(
                    max = 50,
                    message = "First name cannot exceed 50 characters"
            )
            String firstName,

            // Last name
            @NotBlank(message = "Last name is required")
            @Size(
                    max = 50,
                    message = "Last name cannot exceed 50 characters"
            )
            String lastName,

            // Email
            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email address")
            String email,

            // Password
            @NotBlank(message = "Password is required")
            @Size(
                    min = 8,
                    message = "Password must contain at least 8 characters"
            )
            String password,

            // US Phone Number
            @NotBlank(message = "Phone number is required")
            @Size(
                    min = 10,
                    max = 10,
                    message = "Phone number must contain exactly 10 digits"
            )
            @Pattern(
                    regexp = US_PHONE_PATTERN,
                    message = "Enter a valid 10-digit US phone number. First and fourth digits must be between 2 and 9."
            )
            String phone,

            // Street
            @NotBlank(message = "Street address is required")
            @Size(
                    max = 200,
                    message = "Street address cannot exceed 200 characters"
            )
            String street,

            // City
            @NotBlank(message = "City is required")
            @Size(
                    max = 100,
                    message = "City cannot exceed 100 characters"
            )
            String city,

            // US State
            @NotBlank(message = "State is required")
            @Size(
                    min = 2,
                    max = 2,
                    message = "State code must contain exactly 2 characters"
            )
            @Pattern(
                    regexp = US_STATE_PATTERN,
                    message = "Enter a valid uppercase US state code"
            )
            String state,

            // US ZIP Code
            @NotBlank(message = "ZIP code is required")
            @Size(
                    max = 8,
                    message = "ZIP code cannot exceed 8 characters"
            )
            @Pattern(
                    regexp = US_ZIP_PATTERN,
                    message = "Enter a valid 5-digit US ZIP code"
            )
            String zipCode,

            // TIN Type
            @NotNull(message = "TIN type is required")
            TinType tinType,

            // Tax Identification Number
            @NotBlank(
                    message = "Tax identification number is required"
            )
            @Size(
                    max = 11,
                    message = "Tax identification number cannot exceed 11 characters"
            )
            String taxId,

            // Notification Preferences
            @NotNull(
                    message = "Late notice preference is required"
            )
            Boolean sendLateNotices,

            @NotNull(
                    message = "Payment receipt preference is required"
            )
            Boolean sendPaymentReceipts

    ) {}

    // ==========================================
    // Response DTO
    // ==========================================

    public record CreatedBorrower(
            Long id,
            String email,
            String role,
            String message
    ) {}
}
