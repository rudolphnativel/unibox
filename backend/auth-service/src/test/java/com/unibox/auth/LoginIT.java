package com.unibox.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.unibox.auth.entity.User;
import com.unibox.auth.repository.UserRepository;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class LoginIT {

    private static final String EMAIL = "jane@example.com";
    private static final String PASSWORD = "violet-harbour-lantern-42";
    private static final String COOKIE = "unibox_refresh";

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @BeforeEach
    void createActiveAccount() {
        userRepository.deleteAll();
        User user = new User();
        user.setEmail(EMAIL);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.activate();
        userRepository.save(user);
    }

    @Test
    void signsInAndReadsTheCurrentAccount() throws Exception {
        MvcResult login = login(PASSWORD).andExpect(status().isOk()).andReturn();
        String accessToken =
                JsonPath.read(login.getResponse().getContentAsString(), "$.accessToken");

        mockMvc.perform(
                        get("/api/v1/auth/me")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void rotatesTheRefreshTokenAndRevokesTheFamilyOnReplay() throws Exception {
        Cookie first = login(PASSWORD).andReturn().getResponse().getCookie(COOKIE);

        Cookie second =
                refresh(first)
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getCookie(COOKIE);
        assertThat(second.getValue()).isNotEqualTo(first.getValue());

        refresh(first).andExpect(status().isUnauthorized());
        refresh(second).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesTheSession() throws Exception {
        Cookie cookie = login(PASSWORD).andReturn().getResponse().getCookie(COOKIE);

        mockMvc.perform(post("/api/v1/auth/logout").with(csrf()).cookie(cookie))
                .andExpect(status().isNoContent());

        refresh(cookie).andExpect(status().isUnauthorized());
    }

    @Test
    void locksTheAccountAfterRepeatedFailures() throws Exception {
        for (int attempt = 0; attempt < 5; attempt++) {
            login("wrong-password-123").andExpect(status().isUnauthorized());
        }

        login(PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid email or password."));
    }

    @Test
    void publishesOnlyThePublicKey() throws Exception {
        mockMvc.perform(get("/.well-known/jwks.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys[0].kid").value("test-1"))
                .andExpect(jsonPath("$.keys[0].n").exists())
                .andExpect(jsonPath("$.keys[0].d").doesNotExist());
    }

    private ResultActions login(String password) throws Exception {
        return mockMvc.perform(
                post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"email\": \"%s\", \"password\": \"%s\"}"
                                        .formatted(EMAIL, password)));
    }

    private ResultActions refresh(Cookie cookie) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/refresh").with(csrf()).cookie(cookie));
    }
}
