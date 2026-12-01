package com.unibox.mail.controller;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.unibox.mail.config.MailServiceProperties;
import com.unibox.mail.config.SecurityConfig;
import com.unibox.mail.service.MailAccountService;
import com.unibox.mail.service.ProviderCatalog;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({MailAccountController.class, MailProviderController.class})
@Import({SecurityConfig.class, ProviderCatalog.class, MailAccountControllerTest.Properties.class})
@ActiveProfiles("test")
class MailAccountControllerTest {

    @TestConfiguration
    @EnableConfigurationProperties(MailServiceProperties.class)
    static class Properties {}

    @Autowired private MockMvc mockMvc;

    @MockitoBean private MailAccountService service;

    @Test
    void requiresAnAccessToken() throws Exception {
        mockMvc.perform(get("/api/v1/mail-accounts")).andExpect(status().isUnauthorized());
    }

    @Test
    void listsProviderPresets() throws Exception {
        mockMvc.perform(get("/api/v1/mail-providers").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("GMAIL"))
                .andExpect(jsonPath("$[0].smtpHost").value("smtp.gmail.com"));
    }

    @Test
    void rejectsAnInvalidHostName() throws Exception {
        mockMvc.perform(
                        post("/api/v1/mail-accounts")
                                .with(jwt())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"label": "Work", "emailAddress": "jane@example.com",
                                         "provider": "CUSTOM",
                                         "smtpHost": "http://evil/", "smtpPort": 465, "smtpSecurity": "SSL",
                                         "imapHost": "imap.example.com", "imapPort": 993, "imapSecurity": "SSL",
                                         "username": "jane", "password": "secret"}
                                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.smtpHost").exists());

        verifyNoInteractions(service);
    }
}
