package com.unibox.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.GreenMailUtil;
import com.icegreen.greenmail.util.ServerSetupTest;
import com.unibox.auth.entity.User;
import com.unibox.auth.repository.UserRepository;

import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class PasswordResetIT {

    @RegisterExtension
    static final GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP);

    private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");
    private static final String EMAIL = "jane@example.com";
    private static final String OLD_PASSWORD = "violet-harbour-lantern-42";
    private static final String NEW_PASSWORD = "my new long passphrase";

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @BeforeEach
    void createActiveAccount() {
        userRepository.deleteAll();
        User user = new User();
        user.setEmail(EMAIL);
        user.setPasswordHash(passwordEncoder.encode(OLD_PASSWORD));
        user.activate();
        userRepository.save(user);
    }

    @Test
    void resetsThePasswordAndSignsOutExistingSessions() throws Exception {
        Cookie oldSession =
                login(OLD_PASSWORD)
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getCookie("unibox_refresh");

        postJson("/api/v1/auth/forgot-password", "{\"email\": \"" + EMAIL + "\"}")
                .andExpect(status().isAccepted());
        String token = tokenFrom(awaitEmail());

        postJson(
                        "/api/v1/auth/reset-password",
                        "{\"token\": \"%s\", \"newPassword\": \"%s\"}"
                                .formatted(token, NEW_PASSWORD))
                .andExpect(status().isNoContent());

        login(OLD_PASSWORD).andExpect(status().isUnauthorized());
        login(NEW_PASSWORD).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/refresh").with(csrf()).cookie(oldSession))
                .andExpect(status().isUnauthorized());
        postJson(
                        "/api/v1/auth/reset-password",
                        "{\"token\": \"%s\", \"newPassword\": \"yet another long passphrase\"}"
                                .formatted(token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sendsNothingForAnUnknownAddress() throws Exception {
        postJson("/api/v1/auth/forgot-password", "{\"email\": \"ghost@example.com\"}")
                .andExpect(status().isAccepted());

        assertThat(greenMail.waitForIncomingEmail(1_000, 1)).isFalse();
    }

    private ResultActions login(String password) throws Exception {
        return postJson(
                "/api/v1/auth/login",
                "{\"email\": \"%s\", \"password\": \"%s\"}".formatted(EMAIL, password));
    }

    private ResultActions postJson(String path, String json) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static MimeMessage awaitEmail() {
        assertThat(greenMail.waitForIncomingEmail(5_000, 1)).isTrue();
        return greenMail.getReceivedMessages()[0];
    }

    private static String tokenFrom(MimeMessage message) {
        Matcher matcher = TOKEN.matcher(GreenMailUtil.getBody(message));
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }
}
