package com.unibox.auth.controller;

import com.unibox.auth.config.OpenApiConfig;
import com.unibox.auth.dto.internal.IssuedTokens;
import com.unibox.auth.dto.request.ForgotPasswordRequest;
import com.unibox.auth.dto.request.LoginRequest;
import com.unibox.auth.dto.request.RegisterRequest;
import com.unibox.auth.dto.request.ResetPasswordRequest;
import com.unibox.auth.dto.request.VerifyEmailRequest;
import com.unibox.auth.dto.response.TokenResponse;
import com.unibox.auth.dto.response.UserResponse;
import com.unibox.auth.exception.SessionExpiredException;
import com.unibox.auth.mapper.TokenMapper;
import com.unibox.auth.service.AuthenticationService;
import com.unibox.auth.service.PasswordResetService;
import com.unibox.auth.service.RegistrationService;
import com.unibox.auth.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication")
public class AuthController {

    private final RegistrationService registrationService;
    private final AuthenticationService authenticationService;
    private final PasswordResetService passwordResetService;
    private final UserService userService;
    private final TokenMapper tokenMapper;
    private final RefreshCookies refreshCookies;

    public AuthController(
            RegistrationService registrationService,
            AuthenticationService authenticationService,
            PasswordResetService passwordResetService,
            UserService userService,
            TokenMapper tokenMapper,
            RefreshCookies refreshCookies) {
        this.registrationService = registrationService;
        this.authenticationService = authenticationService;
        this.passwordResetService = passwordResetService;
        this.userService = userService;
        this.tokenMapper = tokenMapper;
        this.refreshCookies = refreshCookies;
    }

    @PostMapping("/register")
    @Operation(
            operationId = "register",
            summary = "Create an account",
            description =
                    "Always answers 202 so that existing accounts cannot be discovered. A"
                            + " verification email is sent to the address.")
    @ApiResponse(responseCode = "202", description = "Request accepted")
    @ApiResponse(responseCode = "400", description = "Invalid email or weak password")
    public ResponseEntity<Void> register(@Valid @RequestBody RegisterRequest request) {
        registrationService.register(request);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/verify-email")
    @Operation(operationId = "verifyEmail", summary = "Confirm an email address")
    @ApiResponse(responseCode = "204", description = "Account activated")
    @ApiResponse(responseCode = "400", description = "Invalid or expired link")
    public ResponseEntity<Void> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        registrationService.verifyEmail(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/login")
    @Operation(
            operationId = "login",
            summary = "Sign in",
            description = "Returns an access token and sets the refresh token cookie.")
    @ApiResponse(responseCode = "200", description = "Signed in")
    @ApiResponse(responseCode = "401", description = "Invalid email or password")
    @ApiResponse(responseCode = "403", description = "Email address not confirmed yet")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return withTokens(authenticationService.login(request));
    }

    @PostMapping("/refresh")
    @Operation(
            operationId = "refresh",
            summary = "Get a new access token",
            description = "Uses and rotates the refresh token cookie.")
    @ApiResponse(responseCode = "200", description = "New tokens issued")
    @ApiResponse(responseCode = "401", description = "Session expired")
    public ResponseEntity<TokenResponse> refresh(
            @Parameter(hidden = true) @CookieValue(name = RefreshCookies.NAME, required = false)
                    String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new SessionExpiredException();
        }
        return withTokens(authenticationService.refresh(refreshToken));
    }

    @PostMapping("/logout")
    @Operation(operationId = "logout", summary = "Sign out and revoke the session")
    @ApiResponse(responseCode = "204", description = "Signed out")
    public ResponseEntity<Void> logout(
            @Parameter(hidden = true) @CookieValue(name = RefreshCookies.NAME, required = false)
                    String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            authenticationService.logout(refreshToken);
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshCookies.clear().toString())
                .build();
    }

    @PostMapping("/forgot-password")
    @Operation(
            operationId = "forgotPassword",
            summary = "Ask for a password reset link",
            description = "Always answers 202, whether or not an account uses this address.")
    @ApiResponse(responseCode = "202", description = "Request accepted")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordResetService.requestReset(request);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/reset-password")
    @Operation(
            operationId = "resetPassword",
            summary = "Choose a new password",
            description = "Signs out every existing session.")
    @ApiResponse(responseCode = "204", description = "Password changed")
    @ApiResponse(responseCode = "400", description = "Invalid link or weak password")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @Operation(
            operationId = "getCurrentUser",
            summary = "Current account",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME))
    @ApiResponse(responseCode = "200", description = "The signed-in account")
    @ApiResponse(responseCode = "401", description = "Missing or invalid access token")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return userService.getUser(UUID.fromString(jwt.getSubject()));
    }

    private ResponseEntity<TokenResponse> withTokens(IssuedTokens tokens) {
        String cookie =
                refreshCookies
                        .create(tokens.refreshToken(), tokens.refreshTokenExpiresAt())
                        .toString();
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie)
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(tokenMapper.toResponse(tokens));
    }
}
