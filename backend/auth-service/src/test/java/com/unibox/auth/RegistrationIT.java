package com.unibox.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.GreenMailUtil;
import com.icegreen.greenmail.util.ServerSetupTest;
import com.unibox.auth.entity.User;
import com.unibox.auth.repository.UserRepository;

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

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class RegistrationIT {

    @RegisterExtension
    static final GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP);

    private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");
    private static final String PASSWORD = "violet-harbour-lantern-42";

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
    }

    @Test
    void registersVerifiesAndActivatesAnAccount() throws Exception {
        register("jane@example.com", PASSWORD).andExpect(status().isAccepted());

        String token = tokenFrom(awaitSingleEmail());
        User pending = userRepository.findByEmail("jane@example.com").orElseThrow();
        assertThat(pending.isActive()).isFalse();
        assertThat(pending.getPasswordHash()).startsWith("$argon2id$").doesNotContain(PASSWORD);

        verify(token).andExpect(status().isNoContent());
        assertThat(userRepository.findByEmail("jane@example.com").orElseThrow().isActive())
                .isTrue();

        verify(token).andExpect(status().isBadRequest());
    }

    @Test
    void answersTheSameWayForAnExistingAccount() throws Exception {
        register("jane@example.com", PASSWORD).andExpect(status().isAccepted());
        verify(tokenFrom(awaitSingleEmail())).andExpect(status().isNoContent());
        greenMail.reset();

        register("JANE@example.com", "another-long-passphrase-7").andExpect(status().isAccepted());

        MimeMessage notice = awaitSingleEmail();
        assertThat(notice.getSubject()).contains("tried to create");
        assertThat(userRepository.count()).isEqualTo(1);
    }

    private ResultActions register(String email, String password) throws Exception {
        return mockMvc.perform(
                post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"email\": \"%s\", \"password\": \"%s\"}"
                                        .formatted(email, password)));
    }

    private ResultActions verify(String token) throws Exception {
        return mockMvc.perform(
                post("/api/v1/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\": \"%s\"}".formatted(token)));
    }

    private static MimeMessage awaitSingleEmail() {
        assertThat(greenMail.waitForIncomingEmail(5_000, 1)).isTrue();
        MimeMessage[] messages = greenMail.getReceivedMessages();
        assertThat(messages).hasSize(1);
        return messages[0];
    }

    private static String tokenFrom(MimeMessage message) {
        Matcher matcher = TOKEN.matcher(GreenMailUtil.getBody(message));
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }
}
