package com.unibox.auth.controller;

import com.unibox.auth.dto.request.RegisterRequest;
import com.unibox.auth.dto.request.VerifyEmailRequest;
import com.unibox.auth.service.RegistrationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication")
public class AuthController {

    private final RegistrationService registrationService;

    public AuthController(RegistrationService registrationService) {
        this.registrationService = registrationService;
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
}
