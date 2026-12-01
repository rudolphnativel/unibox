package com.unibox.mail;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.icegreen.greenmail.configuration.GreenMailConfiguration;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.GreenMailUtil;
import com.icegreen.greenmail.util.ServerSetupTest;
import com.jayway.jsonpath.JsonPath;
import com.unibox.mail.repository.InboxMessageRepository;
import com.unibox.mail.repository.MailAccountRepository;

import jakarta.mail.Message;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;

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
class InboxSyncIT {

    @RegisterExtension
    static final GreenMailExtension greenMail =
            new GreenMailExtension(ServerSetupTest.SMTP_IMAP)
                    .withConfiguration(
                            GreenMailConfiguration.aConfig()
                                    .withUser("jane@localhost", "jane", "app-password"));

    private static final UUID JANE = UUID.randomUUID();

    @Autowired private MockMvc mockMvc;
    @Autowired private MailAccountRepository accounts;
    @Autowired private InboxMessageRepository messages;

    @BeforeEach
    void connectAccount() throws Exception {
        messages.deleteAll();
        accounts.deleteAll();
        mockMvc.perform(
                        post("/api/v1/mail-accounts")
                                .with(as(JANE))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"label": "Personal", "emailAddress": "jane@localhost",
                                         "provider": "CUSTOM",
                                         "smtpHost": "localhost", "smtpPort": 3025, "smtpSecurity": "NONE",
                                         "imapHost": "localhost", "imapPort": 3143, "imapSecurity": "NONE",
                                         "username": "jane", "password": "app-password"}
                                        """))
                .andExpect(status().isCreated());
    }

    @Test
    void copiesNewMessagesOnceAndSanitisesTheirHtml() throws Exception {
        GreenMailUtil.sendTextEmail(
                "jane@localhost",
                "bob@localhost",
                "Plain hello",
                "First message",
                ServerSetupTest.SMTP);
        sendHtml("Rich hello", "<p onclick=\"x()\">Hi <b>Jane</b></p><script>alert(1)</script>");
        greenMail.waitForIncomingEmail(5_000, 2);

        mockMvc.perform(post("/api/v1/messages/sync").with(as(JANE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newMessages").value(2))
                .andExpect(jsonPath("$.errors.length()").value(0));
        mockMvc.perform(post("/api/v1/messages/sync").with(as(JANE)))
                .andExpect(jsonPath("$.newMessages").value(0));

        String inbox =
                mockMvc.perform(get("/api/v1/messages").with(as(JANE)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.totalElements").value(2))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String richId =
                JsonPath.<java.util.List<String>>read(
                                inbox, "$.content[?(@.subject == 'Rich hello')].id")
                        .getFirst();

        mockMvc.perform(get("/api/v1/messages/" + richId).with(as(JANE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.htmlBody").value(containsString("<b>Jane</b>")))
                .andExpect(jsonPath("$.htmlBody").value(not(containsString("script"))))
                .andExpect(jsonPath("$.htmlBody").value(not(containsString("onclick"))))
                .andExpect(jsonPath("$.seen").value(false));

        mockMvc.perform(
                        patch("/api/v1/messages/" + richId)
                                .with(as(JANE))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"seen\": true}"))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/messages/" + richId).with(as(JANE)))
                .andExpect(jsonPath("$.seen").value(true));

        mockMvc.perform(get("/api/v1/messages/" + richId).with(as(UUID.randomUUID())))
                .andExpect(status().isNotFound());
    }

    private static void sendHtml(String subject, String html) throws Exception {
        MimeMessage message = new MimeMessage(GreenMailUtil.getSession(ServerSetupTest.SMTP));
        message.setFrom(new InternetAddress("bob@localhost"));
        message.setRecipient(Message.RecipientType.TO, new InternetAddress("jane@localhost"));
        message.setSubject(subject);
        MimeBodyPart text = new MimeBodyPart();
        text.setText("Hi Jane", "UTF-8");
        MimeBodyPart rich = new MimeBodyPart();
        rich.setContent(html, "text/html; charset=UTF-8");
        message.setContent(new MimeMultipart("alternative", text, rich));
        GreenMailUtil.sendMimeMessage(message);
    }

    private static RequestPostProcessor as(UUID user) {
        return jwt().jwt(token -> token.subject(user.toString()));
    }
}
