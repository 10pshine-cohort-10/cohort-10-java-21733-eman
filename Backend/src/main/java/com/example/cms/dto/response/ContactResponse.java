package com.example.cms.dto.response;

import java.util.List;

public record ContactResponse(
        Long id,
        long revision,
        String firstName,
        String lastName,
        String title,
        List<EmailItem> emails,
        List<PhoneItem> phoneNumbers
) {

    public record EmailItem(Long id, String label, String email) {
    }

    public record PhoneItem(Long id, String label, String phoneNumber) {
    }
}
