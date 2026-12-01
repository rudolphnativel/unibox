package com.unibox.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.icegreen.greenmail.configuration.GreenMailConfiguration;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import com.jayway.jsonpath.JsonPath;
import com.unibox.mail.entity.MailAccount;
import com.unibox.mail.repository.MailAccountRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.UUID;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class MailAccountIT {

    @RegisterExtension
    static final GreenMailExtension greenMail =
            new GreenMailExtension(ServerSetupTest.SMTP_IMAP)
                    .withConfiguration(
                            GreenMailConfiguration.aConfig()
                                    .withUser("jane@localhost", "jane", "app-password"));

    private static final UUID JANE = UUID.randomUUID();
    private static final UUID JOHN = UUID.randomUUID();

    @Autowired private MockMvc mockMvc;
    @Autowired private MailAccountRepository repository;

    @BeforeEach
    void cleanDatabase() {
        repository.deleteAll();
    }

    @Test
    void connectsAnAccountWithoutEverReturningItsPassword() throws Exception {
        String location =
                mockMvc.perform(
                                post("/api/v1/mail-accounts")
                                        .with(as(JANE))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(account("app-password")))
                        .andExpect(status().isCreated())
                        .andExpect(header().exists("Location"))
                        .andExpect(jsonPath("$.password").doesNotExist())
                        .andExpect(jsonPath("$.encryptedPassword").doesNotExist())
                        .andReturn()
                        .getResponse()
                        .getHeader("Location");

        MailAccount stored = repository.findAll().getFirst();
        assertThat(stored.getUserId()).isEqualTo(JANE);
        assertThat(stored.getEncryptedPassword()).startsWith("v1:").doesNotContain("app-password");

        mockMvc.perform(get(location).with(as(JANE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emailAddress").value("jane@localhost"));
    }

    @Test
    void neverShowsAnAccountToAnotherUser() throws Exception {
        String body =
                mockMvc.perform(
                                post("/api/v1/mail-accounts")
                                        .with(as(JANE))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(account("app-password")))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String id = JsonPath.read(body, "$.id");

        mockMvc.perform(get("/api/v1/mail-accounts/" + id).with(as(JOHN)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/mail-accounts").with(as(JOHN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void testsTheConnectionToBothServers() throws Exception {
        mockMvc.perform(
                        post("/api/v1/mail-accounts/test")
                                .with(as(JANE))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(account("app-password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.smtpOk").value(true))
                .andExpect(jsonPath("$.imapOk").value(true));

        mockMvc.perform(
                        post("/api/v1/mail-accounts/test")
                                .with(as(JANE))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(account("wrong-password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imapOk").value(false))
                .andExpect(
                        jsonPath("$.imapError")
                                .value(
                                        org.hamcrest.Matchers.containsString(
                                                "Authentication failed")));
    }

    @Test
    void refusesServersOnPortsThatAreNotAllowed() throws Exception {
        mockMvc.perform(
                        post("/api/v1/mail-accounts")
                                .with(as(JANE))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(account("app-password").replace("3025", "6379")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Port 6379 is not allowed."));
    }

    private static RequestPostProcessor as(UUID user) {
        return jwt().jwt(token -> token.subject(user.toString()));
    }

    private static String account(String password) {
        return """
                {
                  "label": "Personal",
                  "emailAddress": "jane@localhost",
                  "displayName": "Jane",
                  "provider": "CUSTOM",
                  "smtpHost": "localhost",
                  "smtpPort": 3025,
                  "smtpSecurity": "NONE",
                  "imapHost": "localhost",
                  "imapPort": 3143,
                  "imapSecurity": "NONE",
                  "username": "jane",
                  "password": "%s"
                }
                """
                .formatted(password);
    }
}
