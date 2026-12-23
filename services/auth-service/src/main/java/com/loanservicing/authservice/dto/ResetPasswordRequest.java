
package com.loanservicing.authservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
        @NotBlank
        @Email
        String email,

        @NotBlank(message = "OTP is required")
        @Pattern(regexp = "^[0-9]{6}$", message = "OTP must contain 6 digits")
        String otp,

        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 72,
                message = "Password must contain 8 to 72 characters")
        String newPassword
) {}
