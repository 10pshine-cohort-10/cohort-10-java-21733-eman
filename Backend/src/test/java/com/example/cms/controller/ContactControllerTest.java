package com.example.cms.controller;

import com.example.cms.dto.request.ContactRequest;
import com.example.cms.dto.response.ContactResponse;
import com.example.cms.dto.response.PageResponse;
import com.example.cms.exception.ConflictException;
import com.example.cms.exception.GlobalExceptionHandler;
import com.example.cms.exception.ResourceNotFoundException;
import com.example.cms.service.ContactService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ContactControllerTest {

    private static final String IDENTIFIER = "owner@example.com";

    private static final String VALID_BODY = """
            {"firstName":"Ayesha","lastName":"Khan","title":"Engineer","revision":0,
             "emails":[{"label":"work","email":"ayesha@example.com"}],
             "phoneNumbers":[{"label":"home","phoneNumber":"+92 300 1234567"}]}
            """;

    @Mock
    private ContactService contactService;

    private MockMvc mockMvc;
    private final Authentication authentication =
            new UsernamePasswordAuthenticationToken(IDENTIFIER, null, List.of());

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ContactController(contactService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private static ContactResponse sampleResponse() {
        return new ContactResponse(1L, 0L, "Ayesha", "Khan", "Engineer",
                List.of(new ContactResponse.EmailItem(1L, "work", "ayesha@example.com")),
                List.of(new ContactResponse.PhoneItem(1L, "home", "+92 300 1234567")));
    }

    @Test
    void create_validRequest_returns201() throws Exception {
        when(contactService.create(eq(IDENTIFIER), any(ContactRequest.class))).thenReturn(sampleResponse());

        mockMvc.perform(post("/api/contacts")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.revision").value(0))
                .andExpect(jsonPath("$.emails[0].label").value("work"));
    }

    @Test
    void create_blankFirstName_returns400WithFieldError() throws Exception {
        String body = """
                {"firstName":"  ","lastName":"Khan"}
                """;

        mockMvc.perform(post("/api/contacts")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.firstName").exists());

        verifyNoInteractions(contactService);
    }

    @Test
    void create_invalidPhone_returns400() throws Exception {
        String body = """
                {"firstName":"Ayesha","lastName":"Khan",
                 "phoneNumbers":[{"label":"home","phoneNumber":"abc@example.com"}]}
                """;

        mockMvc.perform(post("/api/contacts")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors['phoneNumbers[0].phoneNumber']").exists());

        verifyNoInteractions(contactService);
    }

    @Test
    void create_nullEmailEntry_returns400() throws Exception {
        String body = """
                {"firstName":"Ayesha","lastName":"Khan","emails":[null]}
                """;

        mockMvc.perform(post("/api/contacts")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors['emails[0]']").exists());

        verifyNoInteractions(contactService);
    }

    @Test
    void create_nullPhoneEntry_returns400() throws Exception {
        String body = """
                {"firstName":"Ayesha","lastName":"Khan","phoneNumbers":[null]}
                """;

        mockMvc.perform(post("/api/contacts")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors['phoneNumbers[0]']").exists());

        verifyNoInteractions(contactService);
    }

    @Test
    void create_malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/api/contacts")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON request body"));
    }

    @Test
    void get_missingContact_returns404() throws Exception {
        when(contactService.get(IDENTIFIER, 99L)).thenThrow(new ResourceNotFoundException("Contact not found"));

        mockMvc.perform(get("/api/contacts/99").principal(authentication))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Contact not found"));
    }

    @Test
    void get_nonNumericId_returns400() throws Exception {
        mockMvc.perform(get("/api/contacts/abc").principal(authentication))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(contactService);
    }

    @Test
    void list_passesQueryParametersToService() throws Exception {
        when(contactService.list(IDENTIFIER, "ann", 1, 5))
                .thenReturn(new PageResponse<>(List.of(sampleResponse()), 1, 5, 6, 2));

        mockMvc.perform(get("/api/contacts")
                        .principal(authentication)
                        .param("search", "ann")
                        .param("page", "1")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(6))
                .andExpect(jsonPath("$.content[0].firstName").value("Ayesha"));

        verify(contactService).list(IDENTIFIER, "ann", 1, 5);
    }

    @Test
    void update_validRequest_returns200() throws Exception {
        when(contactService.update(eq(IDENTIFIER), eq(1L), any(ContactRequest.class))).thenReturn(sampleResponse());

        mockMvc.perform(put("/api/contacts/1")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName").value("Khan"));
    }

    @Test
    void update_staleRevision_returns409() throws Exception {
        when(contactService.update(eq(IDENTIFIER), eq(1L), any(ContactRequest.class)))
                .thenThrow(new ConflictException("This contact was changed by someone else."));

        mockMvc.perform(put("/api/contacts/1")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void delete_existingContact_returns204() throws Exception {
        mockMvc.perform(delete("/api/contacts/1").principal(authentication).param("revision", "0"))
                .andExpect(status().isNoContent());

        verify(contactService).delete(IDENTIFIER, 1L, 0L);
    }

    @Test
    void delete_missingRevision_returns400() throws Exception {
        mockMvc.perform(delete("/api/contacts/1").principal(authentication))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(contactService);
    }

    @Test
    void delete_staleRevision_returns409() throws Exception {
        doThrow(new ConflictException("This contact was changed by someone else."))
                .when(contactService).delete(IDENTIFIER, 1L, 0L);

        mockMvc.perform(delete("/api/contacts/1").principal(authentication).param("revision", "0"))
                .andExpect(status().isConflict());
    }

    @Test
    void create_phoneWithSurroundingSpaces_isTrimmedBeforeValidation() throws Exception {
        when(contactService.create(eq(IDENTIFIER), any(ContactRequest.class))).thenReturn(sampleResponse());
        String body = """
                {"firstName":"Ayesha","lastName":"Khan",
                 "phoneNumbers":[{"label":" home ","phoneNumber":" +92 300 1234567 "}]}
                """;

        mockMvc.perform(post("/api/contacts")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        ArgumentCaptor<ContactRequest> captor = ArgumentCaptor.forClass(ContactRequest.class);
        verify(contactService).create(eq(IDENTIFIER), captor.capture());
        assertEquals("+92 300 1234567", captor.getValue().phoneNumbers().get(0).phoneNumber());
        assertEquals("home", captor.getValue().phoneNumbers().get(0).label());
    }

    @Test
    void create_phoneTooShortOnceTrimmed_returns400() throws Exception {
        String body = """
                {"firstName":"Ayesha","lastName":"Khan",
                 "phoneNumbers":[{"label":"home","phoneNumber":"123456 "}]}
                """;

        mockMvc.perform(post("/api/contacts")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors['phoneNumbers[0].phoneNumber']").exists());

        verifyNoInteractions(contactService);
    }

    @Test
    void wrongMethod_returns405() throws Exception {
        mockMvc.perform(post("/api/contacts/1").principal(authentication))
                .andExpect(status().isMethodNotAllowed());
    }
}
