
package com.loanservicing.borrowerservice.dto;

import com.loanservicing.borrowerservice.borrower.TinType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateBorrowerRequest(

        @NotBlank
        @Size(max = 80)
        String firstName,

        @NotBlank
        @Size(max = 80)
        String lastName,

        @NotBlank
        @Email
        @Size(max = 150)
        String email,

        @NotBlank
        @Size(min = 8, max = 100)
        String password,

        @Size(max = 30)
        String phone,

        @Size(max = 255)
        String street,

        @Size(max = 100)
        String city,

        @Size(max = 30)
        String state,

        @Size(max = 15)
        String zipCode,

        @NotNull
        TinType tinType,

        @NotBlank
        @Size(max = 20)
        String tin,

        Boolean sendLateNotices,

        Boolean sendPaymentReceipts
) {}
