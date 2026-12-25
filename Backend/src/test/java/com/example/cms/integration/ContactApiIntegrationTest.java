package com.example.cms.integration;

import com.example.cms.ContactManagementSystemApplication;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = ContactManagementSystemApplication.class,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:testdb;MODE=MySQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "jwt.secret=test-only-secret-key-at-least-32-bytes-long",
                "jwt.expiration-ms=3600000"
        }
)
class ContactApiIntegrationTest {

    private static final String CONTACTS_URL = "/api/contacts";
    private static final String AUTHORIZATION = "Authorization";

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private String registerAndGetBearerToken() throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        String body = """
                {"firstName":"Test","lastName":"User","email":"%s","password":"secret123"}
                """.formatted(email);

        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String token = JsonPath.read(response, "$.token");
        return "Bearer " + token;
    }

    private static String contactJson(String first, String last) {
        return """
                {"firstName":"%s","lastName":"%s","title":"Engineer",
                 "emails":[{"label":"work","email":"%s.%s@example.com"}],
                 "phoneNumbers":[{"label":"home","phoneNumber":"+92 300 1234567"}]}
                """.formatted(first, last, first.toLowerCase(), last.toLowerCase());
    }

    private static String updateJson(String first, String last, long revision) {
        return """
                {"firstName":"%s","lastName":"%s","title":"Engineer","revision":%d,
                 "emails":[{"label":"work","email":"%s.%s@example.com"}],
                 "phoneNumbers":[{"label":"home","phoneNumber":"+92 300 1234567"}]}
                """.formatted(first, last, revision, first.toLowerCase(), last.toLowerCase());
    }

    private long createContact(String bearer, String first, String last) throws Exception {
        String response = mockMvc.perform(post(CONTACTS_URL)
                        .header(AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(contactJson(first, last)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Number id = JsonPath.read(response, "$.id");
        return id.longValue();
    }

    @Test
    void listContacts_withoutToken_returns401() throws Exception {
        mockMvc.perform(get(CONTACTS_URL))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void contactLifecycle_createReadUpdateDelete() throws Exception {
        String bearer = registerAndGetBearerToken();
        long id = createContact(bearer, "Ayesha", "Khan");

        mockMvc.perform(get(CONTACTS_URL + "/" + id).header(AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Ayesha"))
                .andExpect(jsonPath("$.emails[0].label").value("work"))
                .andExpect(jsonPath("$.phoneNumbers[0].label").value("home"));

        mockMvc.perform(put(CONTACTS_URL + "/" + id)
                        .header(AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson("Aisha", "Khan", 0)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Aisha"))
                .andExpect(jsonPath("$.revision").value(1))
                .andExpect(jsonPath("$.emails.length()").value(1))
                .andExpect(jsonPath("$.emails[0].id").isNumber());

        mockMvc.perform(delete(CONTACTS_URL + "/" + id).header(AUTHORIZATION, bearer).param("revision", "1"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(CONTACTS_URL + "/" + id).header(AUTHORIZATION, bearer))
                .andExpect(status().isNotFound());
    }

    @Test
    void contactsOfAnotherUser_areNotVisibleOrModifiable() throws Exception {
        String owner = registerAndGetBearerToken();
        String intruder = registerAndGetBearerToken();
        long id = createContact(owner, "Ayesha", "Khan");

        mockMvc.perform(get(CONTACTS_URL + "/" + id).header(AUTHORIZATION, intruder))
                .andExpect(status().isNotFound());

        mockMvc.perform(put(CONTACTS_URL + "/" + id)
                        .header(AUTHORIZATION, intruder)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson("Hacked", "Name", 0)))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete(CONTACTS_URL + "/" + id).header(AUTHORIZATION, intruder).param("revision", "0"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get(CONTACTS_URL).header(AUTHORIZATION, intruder))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get(CONTACTS_URL + "/" + id).header(AUTHORIZATION, owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Ayesha"));
    }

    @Test
    void listContacts_paginatesResults() throws Exception {
        String bearer = registerAndGetBearerToken();
        createContact(bearer, "Anna", "One");
        createContact(bearer, "Bella", "Two");
        createContact(bearer, "Carla", "Three");

        mockMvc.perform(get(CONTACTS_URL)
                        .header(AUTHORIZATION, bearer)
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].firstName").value("Anna"));
    }

    @Test
    void searchContacts_matchesNamesAndTreatsWildcardsLiterally() throws Exception {
        String bearer = registerAndGetBearerToken();
        createContact(bearer, "Ayesha", "Khan");
        createContact(bearer, "Bilal", "Ahmed");

        mockMvc.perform(get(CONTACTS_URL).header(AUTHORIZATION, bearer).param("search", "ayes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].lastName").value("Khan"));

        mockMvc.perform(get(CONTACTS_URL).header(AUTHORIZATION, bearer).param("search", "Ayesha K"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get(CONTACTS_URL).header(AUTHORIZATION, bearer).param("search", "%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get(CONTACTS_URL).header(AUTHORIZATION, bearer).param("search", "_"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void searchContacts_tooLongSearch_returns400() throws Exception {
        String bearer = registerAndGetBearerToken();

        mockMvc.perform(get(CONTACTS_URL)
                        .header(AUTHORIZATION, bearer)
                        .param("search", "a".repeat(101)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createContact_withInvalidBody_returns400() throws Exception {
        String bearer = registerAndGetBearerToken();

        mockMvc.perform(post(CONTACTS_URL)
                        .header(AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\" \",\"lastName\":\"Khan\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.firstName").exists());
    }

    @Test
    void updateContact_withStaleRevision_returns409AndKeepsNewerData() throws Exception {
        String bearer = registerAndGetBearerToken();
        long id = createContact(bearer, "Ayesha", "Khan");

        mockMvc.perform(put(CONTACTS_URL + "/" + id)
                        .header(AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson("Aisha", "Khan", 0)))
                .andExpect(status().isOk());

        mockMvc.perform(put(CONTACTS_URL + "/" + id)
                        .header(AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson("Stale", "Draft", 0)))
                .andExpect(status().isConflict());

        mockMvc.perform(get(CONTACTS_URL + "/" + id).header(AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Aisha"))
                .andExpect(jsonPath("$.revision").value(1));
    }

    @Test
    void updateContact_withoutRevision_returns400() throws Exception {
        String bearer = registerAndGetBearerToken();
        long id = createContact(bearer, "Ayesha", "Khan");

        mockMvc.perform(put(CONTACTS_URL + "/" + id)
                        .header(AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(contactJson("Aisha", "Khan")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createContact_withNullEmailEntry_returns400() throws Exception {
        String bearer = registerAndGetBearerToken();

        mockMvc.perform(post(CONTACTS_URL)
                        .header(AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"A\",\"lastName\":\"B\",\"emails\":[null]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteContact_withStaleRevision_returns409AndKeepsContact() throws Exception {
        String bearer = registerAndGetBearerToken();
        long id = createContact(bearer, "Ayesha", "Khan");

        mockMvc.perform(put(CONTACTS_URL + "/" + id)
                        .header(AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson("Aisha", "Khan", 0)))
                .andExpect(status().isOk());

        mockMvc.perform(delete(CONTACTS_URL + "/" + id).header(AUTHORIZATION, bearer).param("revision", "0"))
                .andExpect(status().isConflict());

        mockMvc.perform(get(CONTACTS_URL + "/" + id).header(AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Aisha"));
    }

    @Test
    void deleteContact_withoutRevision_returns400() throws Exception {
        String bearer = registerAndGetBearerToken();
        long id = createContact(bearer, "Ayesha", "Khan");

        mockMvc.perform(delete(CONTACTS_URL + "/" + id).header(AUTHORIZATION, bearer))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listContacts_withDefaultPaging_returnsFirstPage() throws Exception {
        String bearer = registerAndGetBearerToken();
        createContact(bearer, "Ayesha", "Khan");

        mockMvc.perform(get(CONTACTS_URL).header(AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.size").value(10));

        mockMvc.perform(get(CONTACTS_URL).header(AUTHORIZATION, bearer).param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(5));
    }
}
