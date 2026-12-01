package com.unibox.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.icegreen.greenmail.configuration.GreenMailConfiguration;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.GreenMailUtil;
import com.icegreen.greenmail.util.ServerSetupTest;
import com.jayway.jsonpath.JsonPath;
import com.unibox.mail.repository.MailAccountRepository;
import com.unibox.mail.repository.SentMessageRepository;

import jakarta.mail.internet.MimeMessage;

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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.UUID;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class SendMessageIT {

    @RegisterExtension
    static final GreenMailExtension greenMail =
            new GreenMailExtension(ServerSetupTest.SMTP_IMAP)
                    .withConfiguration(
                            GreenMailConfiguration.aConfig()
                                    .withUser("jane@localhost", "jane", "app-password"));

    private static final UUID JANE = UUID.randomUUID();

    @Autowired private MockMvc mockMvc;
    @Autowired private MailAccountRepository accounts;
    @Autowired private SentMessageRepository sentMessages;

    private String accountId;

    @BeforeEach
    void connectAccount() throws Exception {
        sentMessages.deleteAll();
        accounts.deleteAll();
        String body =
                mockMvc.perform(
                                post("/api/v1/mail-accounts")
                                        .with(as(JANE))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                """
                                                {"label": "Personal", "emailAddress": "jane@localhost",
                                                 "displayName": "Jane Doe", "provider": "CUSTOM",
                                                 "smtpHost": "localhost", "smtpPort": 3025, "smtpSecurity": "NONE",
                                                 "imapHost": "localhost", "imapPort": 3143, "imapSecurity": "NONE",
                                                 "username": "jane", "password": "app-password"}
                                                """))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        accountId = JsonPath.read(body, "$.id");
    }

    @Test
    void sendsThroughTheAccountServerAndKeepsAHistory() throws Exception {
        send("Hello from Unibox").andExpect(status().isCreated());

        assertThat(greenMail.waitForIncomingEmail(5_000, 1)).isTrue();
        MimeMessage received = greenMail.getReceivedMessages()[0];
        assertThat(received.getSubject()).isEqualTo("Hello from Unibox");
        assertThat(received.getFrom()[0].toString())
                .contains("Jane Doe")
                .contains("jane@localhost");
        assertThat(GreenMailUtil.getBody(received)).contains("Body text");

        mockMvc.perform(get("/api/v1/messages/sent").with(as(JANE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].to[0]").value("bob@localhost"));
    }

    @Test
    void refusesHeaderInjectionInTheSubject() throws Exception {
        send("Hello\\r\\nBcc: victim@example.com").andExpect(status().isBadRequest());
    }

    @Test
    void enforcesTheHourlyQuota() throws Exception {
        for (int sent = 0; sent < 3; sent++) {
            send("Message " + sent).andExpect(status().isCreated());
        }

        send("One too many").andExpect(status().isTooManyRequests());
    }

    @Test
    void cannotSendFromAnotherUsersAccount() throws Exception {
        mockMvc.perform(
                        post("/api/v1/messages/send")
                                .with(as(UUID.randomUUID()))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(message("Hijack")))
                .andExpect(status().isNotFound());
    }

    private ResultActions send(String subject) throws Exception {
        return mockMvc.perform(
                post("/api/v1/messages/send")
                        .with(as(JANE))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(message(subject)));
    }

    private String message(String subject) {
        return """
                {"accountId": "%s", "to": ["bob@localhost"], "subject": "%s", "body": "Body text"}
                """
                .formatted(accountId, subject);
    }

    private static RequestPostProcessor as(UUID user) {
        return jwt().jwt(token -> token.subject(user.toString()));
    }
}
