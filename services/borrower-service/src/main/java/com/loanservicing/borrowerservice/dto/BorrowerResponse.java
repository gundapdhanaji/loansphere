
package com.loanservicing.borrowerservice.dto;

import com.loanservicing.borrowerservice.borrower.TinType;

public record BorrowerResponse(
        Long id,
        Long userId,
        String firstName,
        String lastName,
        String fullName,
        String email,
        String phone,
        String street,
        String city,
        String state,
        String zipCode,
        TinType tinType,
        String maskedTin,
        boolean sendLateNotices,
        boolean sendPaymentReceipts
) {}
