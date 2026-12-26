package com.example.cms.controller;

import com.example.cms.dto.request.ContactRequest;
import com.example.cms.dto.response.ContactResponse;
import com.example.cms.dto.response.PageResponse;
import com.example.cms.service.ContactService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/contacts")
public class ContactController {

    private final ContactService contactService;

    public ContactController(ContactService contactService) {
        this.contactService = contactService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<ContactResponse>> list(
            Authentication authentication,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(contactService.list(authentication.getName(), search, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ContactResponse> get(Authentication authentication, @PathVariable Long id) {
        return ResponseEntity.ok(contactService.get(authentication.getName(), id));
    }

    @PostMapping
    public ResponseEntity<ContactResponse> create(
            Authentication authentication,
            @Valid @RequestBody ContactRequest request
    ) {
        ContactResponse created = contactService.create(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ContactResponse> update(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody ContactRequest request
    ) {
        return ResponseEntity.ok(contactService.update(authentication.getName(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            Authentication authentication,
            @PathVariable Long id,
            @RequestParam long revision
    ) {
        contactService.delete(authentication.getName(), id, revision);
        return ResponseEntity.noContent().build();
    }
}
