package com.example.cms.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ContactRequest(
        @NotBlank(message = "First name is required")
        @Size(max = 100, message = "First name must not exceed 100 characters")
        String firstName,

        @NotBlank(message = "Last name is required")
        @Size(max = 100, message = "Last name must not exceed 100 characters")
        String lastName,

        @Size(max = 100, message = "Title must not exceed 100 characters")
        String title,

        @Size(max = 10, message = "A contact can have at most 10 email addresses")
        List<@NotNull(message = "Email entries must not be null") @Valid EmailRequest> emails,

        @Size(max = 10, message = "A contact can have at most 10 phone numbers")
        List<@NotNull(message = "Phone entries must not be null") @Valid PhoneRequest> phoneNumbers,

        @PositiveOrZero(message = "Revision must not be negative")
        Long revision
) {
}
