package com.unibox.auth.controller;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.unibox.auth.config.AuthProperties;
import com.unibox.auth.config.ClockConfig;
import com.unibox.auth.config.JwtProperties;
import com.unibox.auth.config.SecurityConfig;
import com.unibox.auth.dto.internal.IssuedTokens;
import com.unibox.auth.exception.InvalidTokenException;
import com.unibox.auth.mapper.TokenMapperImpl;
import com.unibox.auth.service.AuthenticationService;
import com.unibox.auth.service.PasswordResetService;
import com.unibox.auth.service.RegistrationService;
import com.unibox.auth.service.UserService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

@WebMvcTest(AuthController.class)
@Import({
    SecurityConfig.class,
    ClockConfig.class,
    TokenMapperImpl.class,
    RefreshCookies.class,
    AuthControllerTest.Properties.class
})
@ActiveProfiles("test")
class AuthControllerTest {

    @TestConfiguration
    @EnableConfigurationProperties({AuthProperties.class, JwtProperties.class})
    static class Properties {}

    @Autowired private MockMvc mockMvc;

    @MockitoBean private RegistrationService registrationService;
    @MockitoBean private AuthenticationService authenticationService;
    @MockitoBean private PasswordResetService passwordResetService;
    @MockitoBean private UserService userService;
    @MockitoBean private JwtDecoder jwtDecoder;

    @Test
    void setsTheRefreshTokenInAHardenedCookie() throws Exception {
        when(authenticationService.login(any()))
                .thenReturn(
                        new IssuedTokens(
                                "access", 600, "refresh", Instant.now().plusSeconds(3600)));

        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"email": "jane@example.com", "password": "violet-harbour-lantern-42"}
                                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(600))
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(
                        header().string(
                                        HttpHeaders.SET_COOKIE,
                                        allOf(
                                                startsWith("unibox_refresh=refresh"),
                                                containsString("Path=/api/v1/auth"),
                                                containsString("HttpOnly"),
                                                containsString("Secure"),
                                                containsString("SameSite=Strict"))));
    }

    @Test
    void refusesARefreshWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")).andExpect(status().isForbidden());
    }

    @Test
    void acceptsAResetRequestForAnyAddress() throws Exception {
        mockMvc.perform(
                        post("/api/v1/auth/forgot-password")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"email\": \"nobody@example.com\"}"))
                .andExpect(status().isAccepted());
    }

    @Test
    void refusesARefreshWithoutCookie() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh").with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requiresATokenForTheCurrentUser() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void acceptsAValidRegistration() throws Exception {
        mockMvc.perform(
                        post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"email": "jane@example.com", "password": "violet-harbour-lantern-42"}
                                        """))
                .andExpect(status().isAccepted());
    }

    @Test
    void reportsEachInvalidFieldAsAProblemDetail() throws Exception {
        mockMvc.perform(
                        post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"email": "not-an-email", "password": "short"}
                                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());

        verifyNoInteractions(registrationService);
    }

    @Test
    void rejectsUnknownJsonProperties() throws Exception {
        mockMvc.perform(
                        post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"email": "jane@example.com", "password": "violet-harbour-lantern-42", "status": "ACTIVE"}
                                        """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(registrationService);
    }

    @Test
    void answersAnInvalidVerificationLinkWithoutDetails() throws Exception {
        doThrow(new InvalidTokenException()).when(registrationService).verifyEmail(any());

        mockMvc.perform(
                        post("/api/v1/auth/verify-email")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"token\": \"unknown\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("This link is invalid or has expired."));
    }
}
