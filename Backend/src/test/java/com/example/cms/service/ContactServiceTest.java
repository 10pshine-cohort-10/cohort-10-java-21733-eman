package com.example.cms.service;

import com.example.cms.dto.request.ContactRequest;
import com.example.cms.dto.request.EmailRequest;
import com.example.cms.dto.request.PhoneRequest;
import com.example.cms.dto.response.ContactResponse;
import com.example.cms.dto.response.PageResponse;
import com.example.cms.entity.Contact;
import com.example.cms.entity.User;
import com.example.cms.exception.BadRequestException;
import com.example.cms.exception.ConflictException;
import com.example.cms.exception.ResourceNotFoundException;
import com.example.cms.repository.ContactRepository;
import com.example.cms.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContactServiceTest {

    private static final String IDENTIFIER = "owner@example.com";

    @Mock
    private ContactRepository contactRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ContactService contactService;

    private User owner;

    @BeforeEach
    void setUp() {
        owner = new User();
        owner.setId(1L);
        lenient().when(userRepository.findByIdentifier(IDENTIFIER)).thenReturn(Optional.of(owner));
    }

    private Contact contactWith(String first, String last) {
        Contact contact = new Contact();
        contact.setUser(owner);
        contact.setFirstName(first);
        contact.setLastName(last);
        return contact;
    }

    private static ContactRequest request(String first, String last, String title,
                                          String email, String phone, Long revision) {
        return new ContactRequest(first, last, title,
                List.of(new EmailRequest("work", email)),
                List.of(new PhoneRequest("home", phone)),
                revision);
    }

    @Test
    void list_withoutSearch_returnsMappedPage() {
        Contact contact = contactWith("Ayesha", "Khan");
        Pageable pageable = PageRequest.of(0, 10);
        when(contactRepository.findByUserId(eq(1L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(contact), pageable, 1));

        PageResponse<ContactResponse> result = contactService.list(IDENTIFIER, null, 0, 10);

        assertEquals(1, result.totalElements());
        assertEquals("Ayesha", result.content().get(0).firstName());
        verify(contactRepository, never()).search(anyLong(), anyString(), any(Pageable.class));
    }

    @Test
    void list_clampsPageAndSize() {
        when(contactRepository.findByUserId(eq(1L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        contactService.list(IDENTIFIER, "   ", -5, 1000);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(contactRepository).findByUserId(eq(1L), captor.capture());
        assertEquals(0, captor.getValue().getPageNumber());
        assertEquals(ContactService.MAX_PAGE_SIZE, captor.getValue().getPageSize());
    }

    @Test
    void list_search_escapesLikeWildcards() {
        when(contactRepository.search(eq(1L), anyString(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        contactService.list(IDENTIFIER, "50%_Off", 0, 10);

        verify(contactRepository).search(eq(1L), eq("%50!%!_off%"), any(Pageable.class));
    }

    @Test
    void list_searchTooLong_throwsBadRequest() {
        String tooLong = "a".repeat(ContactService.MAX_SEARCH_LENGTH + 1);

        assertThrows(BadRequestException.class, () -> contactService.list(IDENTIFIER, tooLong, 0, 10));
    }

    @Test
    void list_unknownUser_throwsNotFound() {
        when(userRepository.findByIdentifier("ghost@example.com")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> contactService.list("ghost@example.com", null, 0, 10));
    }

    @Test
    void get_contactOfAnotherUser_throwsNotFound() {
        when(contactRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> contactService.get(IDENTIFIER, 99L));
    }

    @Test
    void get_ownContact_returnsResponse() {
        Contact contact = contactWith("Ayesha", "Khan");
        contact.addEmail("work", "ayesha@example.com");
        when(contactRepository.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(contact));

        ContactResponse response = contactService.get(IDENTIFIER, 5L);

        assertEquals("Khan", response.lastName());
        assertEquals(0, response.revision());
        assertEquals("ayesha@example.com", response.emails().get(0).email());
    }

    @Test
    void create_trimsValuesAndAssignsOwner() {
        ArgumentCaptor<Contact> captor = ArgumentCaptor.forClass(Contact.class);
        when(contactRepository.save(captor.capture())).thenAnswer(invocation -> invocation.getArgument(0));

        ContactResponse response = contactService.create(IDENTIFIER,
                request("  Ayesha ", " Khan  ", "   ", " ayesha@example.com ", " +92 300 1234567 ", null));

        Contact saved = captor.getValue();
        assertSame(owner, saved.getUser());
        assertEquals("Ayesha", saved.getFirstName());
        assertEquals("Khan", saved.getLastName());
        assertNull(saved.getTitle());
        assertEquals("ayesha@example.com", response.emails().get(0).email());
        assertEquals("+92 300 1234567", response.phoneNumbers().get(0).phoneNumber());
    }

    @Test
    void create_withoutEmailsAndPhones_savesEmptyLists() {
        when(contactRepository.save(any(Contact.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ContactResponse response = contactService.create(IDENTIFIER,
                new ContactRequest("Ayesha", "Khan", null, null, null, null));

        assertEquals(0, response.emails().size());
        assertEquals(0, response.phoneNumbers().size());
    }

    @Test
    void update_replacesEmailsAndPhones_andIncrementsRevision() {
        Contact existing = contactWith("Old", "Name");
        existing.addEmail("work", "old@example.com");
        existing.addPhone("home", "+92 300 0000000");
        when(contactRepository.findByIdAndUserIdForUpdate(5L, 1L)).thenReturn(Optional.of(existing));
        when(contactRepository.saveAndFlush(existing)).thenReturn(existing);

        ContactResponse response = contactService.update(IDENTIFIER, 5L,
                request("New", "Person", "Manager", "new@example.com", "+92 321 7654321", 0L));

        assertEquals("New", response.firstName());
        assertEquals("Manager", response.title());
        assertEquals(1, response.revision());
        assertEquals(1, response.emails().size());
        assertEquals("new@example.com", response.emails().get(0).email());
        assertEquals(1, response.phoneNumbers().size());
        assertEquals("+92 321 7654321", response.phoneNumbers().get(0).phoneNumber());
    }

    @Test
    void update_staleRevision_throwsConflictAndLeavesContactUntouched() {
        Contact existing = contactWith("Current", "Name");
        existing.incrementRevision();
        when(contactRepository.findByIdAndUserIdForUpdate(5L, 1L)).thenReturn(Optional.of(existing));
        ContactRequest stale = request("Stale", "Draft", null, "a@example.com", "+92 300 1234567", 0L);

        assertThrows(ConflictException.class, () -> contactService.update(IDENTIFIER, 5L, stale));

        assertEquals("Current", existing.getFirstName());
        verify(contactRepository, never()).saveAndFlush(any(Contact.class));
    }

    @Test
    void update_missingRevision_throwsBadRequest() {
        ContactRequest withoutRevision = request("A", "B", null, "a@example.com", "+92 300 1234567", null);

        assertThrows(BadRequestException.class, () -> contactService.update(IDENTIFIER, 5L, withoutRevision));

        verify(contactRepository, never()).findByIdAndUserIdForUpdate(anyLong(), anyLong());
    }

    @Test
    void update_contactOfAnotherUser_throwsNotFound() {
        when(contactRepository.findByIdAndUserIdForUpdate(7L, 1L)).thenReturn(Optional.empty());
        ContactRequest request = request("A", "B", null, "a@example.com", "+92 300 1234567", 0L);

        assertThrows(ResourceNotFoundException.class, () -> contactService.update(IDENTIFIER, 7L, request));
        verify(contactRepository, never()).saveAndFlush(any(Contact.class));
    }

    @Test
    void delete_ownContact_deletesIt() {
        Contact existing = contactWith("Ayesha", "Khan");
        when(contactRepository.findByIdAndUserIdForUpdate(5L, 1L)).thenReturn(Optional.of(existing));

        contactService.delete(IDENTIFIER, 5L, 0L);

        verify(contactRepository).delete(existing);
    }

    @Test
    void delete_staleRevision_throwsConflictAndKeepsContact() {
        Contact existing = contactWith("Ayesha", "Khan");
        existing.incrementRevision();
        when(contactRepository.findByIdAndUserIdForUpdate(5L, 1L)).thenReturn(Optional.of(existing));

        assertThrows(ConflictException.class, () -> contactService.delete(IDENTIFIER, 5L, 0L));

        verify(contactRepository, never()).delete(any(Contact.class));
    }

    @Test
    void delete_contactOfAnotherUser_throwsNotFound() {
        when(contactRepository.findByIdAndUserIdForUpdate(7L, 1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> contactService.delete(IDENTIFIER, 7L, 0L));
        verify(contactRepository, never()).delete(any(Contact.class));
    }

    @Test
    void list_usesRequestedPageAndSize() {
        when(contactRepository.findByUserId(eq(1L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        contactService.list(IDENTIFIER, null, 2, 5);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(contactRepository).findByUserId(eq(1L), captor.capture());
        assertEquals(2, captor.getValue().getPageNumber());
        assertEquals(5, captor.getValue().getPageSize());
    }

    @Test
    void list_defaultFirstPage_hasPositivePageSize() {
        when(contactRepository.findByUserId(eq(1L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        contactService.list(IDENTIFIER, null, 0, 10);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(contactRepository).findByUserId(eq(1L), captor.capture());
        assertEquals(0, captor.getValue().getPageNumber());
        assertEquals(10, captor.getValue().getPageSize());
    }

    @Test
    void list_hugePageIndex_isCappedSoOffsetFitsInInt() {
        when(contactRepository.findByUserId(eq(1L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        contactService.list(IDENTIFIER, null, Integer.MAX_VALUE, 50);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(contactRepository).findByUserId(eq(1L), captor.capture());
        assertEquals(ContactService.MAX_PAGE, captor.getValue().getPageNumber());
    }
}
