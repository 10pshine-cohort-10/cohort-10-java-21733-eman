package com.example.cms.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PhoneRequest(
        @NotBlank(message = "Phone label is required")
        @Size(max = 30, message = "Phone label must not exceed 30 characters")
        String label,

        @NotBlank(message = "Phone number is required")
        @Size(max = 25, message = "Phone number must not exceed 25 characters")
        @Pattern(regexp = "^\\+?[0-9][0-9\\s-]{6,24}$", message = "Invalid phone number format")
        String phoneNumber
) {

    /**
     * Trim before validation so the value that passes validation is the value that is stored.
     */
    public PhoneRequest {
        label = label == null ? null : label.trim();
        phoneNumber = phoneNumber == null ? null : phoneNumber.trim();
    }
}
