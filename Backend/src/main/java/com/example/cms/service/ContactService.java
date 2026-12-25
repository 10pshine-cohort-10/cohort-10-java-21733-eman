package com.example.cms.service;

import com.example.cms.dto.request.ContactRequest;
import com.example.cms.dto.response.ContactResponse;
import com.example.cms.dto.response.PageResponse;
import com.example.cms.entity.Contact;
import com.example.cms.entity.User;
import com.example.cms.exception.BadRequestException;
import com.example.cms.exception.ConflictException;
import com.example.cms.exception.ResourceNotFoundException;
import com.example.cms.repository.ContactRepository;
import com.example.cms.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class ContactService {

    private static final Logger log = LoggerFactory.getLogger(ContactService.class);

    static final int MAX_PAGE_SIZE = 50;
    static final int MAX_PAGE = Integer.MAX_VALUE / MAX_PAGE_SIZE;
    static final int MAX_SEARCH_LENGTH = 100;
    private static final String CONTACT_NOT_FOUND = "Contact not found";
    private static final String STALE_CONTACT =
            "This contact was changed by someone else. Review the latest version and try again.";

    private final ContactRepository contactRepository;
    private final UserRepository userRepository;

    public ContactService(ContactRepository contactRepository, UserRepository userRepository) {
        this.contactRepository = contactRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<ContactResponse> list(String identifier, String search, int page, int size) {
        User user = getUser(identifier);

        String query = search == null ? "" : search.trim();
        if (query.length() > MAX_SEARCH_LENGTH) {
            throw new BadRequestException("Search text must not exceed " + MAX_SEARCH_LENGTH + " characters");
        }

        Pageable pageable = PageRequest.of(
                Math.clamp(page, 0, MAX_PAGE),
                Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by("firstName", "lastName", "id"));

        Page<Contact> result = query.isEmpty()
                ? contactRepository.findByUserId(user.getId(), pageable)
                : contactRepository.search(user.getId(), toLikePattern(query), pageable);

        List<ContactResponse> content = result.getContent().stream().map(this::toResponse).toList();
        return new PageResponse<>(content, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public ContactResponse get(String identifier, Long id) {
        User user = getUser(identifier);
        Contact contact = contactRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException(CONTACT_NOT_FOUND));
        return toResponse(contact);
    }

    @Transactional
    public ContactResponse create(String identifier, ContactRequest request) {
        User user = getUser(identifier);
        Contact contact = new Contact();
        contact.setUser(user);
        apply(contact, request);
        Contact saved = contactRepository.save(contact);
        log.info("User {} created contact {}", user.getId(), saved.getId());
        return toResponse(saved);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ContactResponse update(String identifier, Long id, ContactRequest request) {
        if (request.revision() == null) {
            throw new BadRequestException("Revision is required to update a contact");
        }
        User user = getUser(identifier);
        Contact contact = findForUpdate(user, id);
        requireCurrentRevision(contact, request.revision());
        apply(contact, request);
        contact.incrementRevision();
        Contact saved = contactRepository.saveAndFlush(contact);
        log.info("User {} updated contact {}", user.getId(), id);
        return toResponse(saved);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(String identifier, Long id, long revision) {
        User user = getUser(identifier);
        Contact contact = findForUpdate(user, id);
        requireCurrentRevision(contact, revision);
        contactRepository.delete(contact);
        log.info("User {} deleted contact {}", user.getId(), id);
    }

    private User getUser(String identifier) {
        return userRepository.findByIdentifier(identifier)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private Contact findForUpdate(User user, Long id) {
        return contactRepository.findByIdAndUserIdForUpdate(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException(CONTACT_NOT_FOUND));
    }

    private static void requireCurrentRevision(Contact contact, long revision) {
        if (contact.getRevision() != revision) {
            throw new ConflictException(STALE_CONTACT);
        }
    }

    /**
     * Lower-cases the text and escapes LIKE wildcards so user input is matched literally.
     */
    static String toLikePattern(String text) {
        String escaped = text.toLowerCase(Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + escaped + "%";
    }

    private static String clean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private void apply(Contact contact, ContactRequest request) {
        contact.setFirstName(request.firstName().trim());
        contact.setLastName(request.lastName().trim());
        contact.setTitle(clean(request.title()));

        contact.clearEmails();
        if (request.emails() != null) {
            request.emails().forEach(e -> contact.addEmail(e.label().trim(), e.email().trim()));
        }

        contact.clearPhones();
        if (request.phoneNumbers() != null) {
            request.phoneNumbers().forEach(p -> contact.addPhone(p.label().trim(), p.phoneNumber().trim()));
        }
    }

    private ContactResponse toResponse(Contact contact) {
        return new ContactResponse(
                contact.getId(),
                contact.getRevision(),
                contact.getFirstName(),
                contact.getLastName(),
                contact.getTitle(),
                contact.getEmails().stream()
                        .map(e -> new ContactResponse.EmailItem(e.getId(), e.getLabel(), e.getEmail()))
                        .toList(),
                contact.getPhones().stream()
                        .map(p -> new ContactResponse.PhoneItem(p.getId(), p.getLabel(), p.getPhoneNumber()))
                        .toList());
    }
}
