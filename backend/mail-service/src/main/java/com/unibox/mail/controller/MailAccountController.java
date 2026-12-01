package com.unibox.mail.controller;

import com.unibox.mail.dto.request.MailAccountRequest;
import com.unibox.mail.dto.response.ConnectionTestResponse;
import com.unibox.mail.dto.response.MailAccountResponse;
import com.unibox.mail.security.CurrentUser;
import com.unibox.mail.service.MailAccountService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/mail-accounts")
@Tag(name = "Mail accounts")
public class MailAccountController {

    private final MailAccountService service;

    public MailAccountController(MailAccountService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(operationId = "listMailAccounts", summary = "Mail accounts of the current user")
    public List<MailAccountResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(CurrentUser.id(jwt));
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getMailAccount", summary = "One mail account")
    @ApiResponse(responseCode = "200", description = "The account")
    @ApiResponse(responseCode = "404", description = "Unknown account or account of another user")
    public MailAccountResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.get(CurrentUser.id(jwt), id);
    }

    @PostMapping
    @Operation(operationId = "createMailAccount", summary = "Connect a mail account")
    @ApiResponse(responseCode = "201", description = "Account connected")
    @ApiResponse(responseCode = "400", description = "Invalid settings or server not allowed")
    public ResponseEntity<MailAccountResponse> create(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MailAccountRequest request) {
        MailAccountResponse created = service.create(CurrentUser.id(jwt), request);
        return ResponseEntity.created(URI.create("/api/v1/mail-accounts/" + created.id()))
                .body(created);
    }

    @PutMapping("/{id}")
    @Operation(
            operationId = "updateMailAccount",
            summary = "Change a mail account",
            description = "Leave the password empty to keep the current one.")
    public MailAccountResponse update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody MailAccountRequest request) {
        return service.update(CurrentUser.id(jwt), id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(operationId = "deleteMailAccount", summary = "Disconnect a mail account")
    @ApiResponse(responseCode = "204", description = "Account removed")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        service.delete(CurrentUser.id(jwt), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/test")
    @Operation(operationId = "testMailSettings", summary = "Test settings before saving them")
    public ConnectionTestResponse testSettings(@Valid @RequestBody MailAccountRequest request) {
        return service.test(request);
    }

    @PostMapping("/{id}/test")
    @Operation(operationId = "testMailAccount", summary = "Test a saved mail account")
    public ConnectionTestResponse test(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.test(CurrentUser.id(jwt), id);
    }
}
