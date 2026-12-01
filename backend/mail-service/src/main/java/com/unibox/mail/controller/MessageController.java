package com.unibox.mail.controller;

import com.unibox.mail.dto.request.SendMessageRequest;
import com.unibox.mail.dto.request.UpdateMessageRequest;
import com.unibox.mail.dto.response.InboxMessageDetail;
import com.unibox.mail.dto.response.InboxMessageSummary;
import com.unibox.mail.dto.response.PageResponse;
import com.unibox.mail.dto.response.SentMessageResponse;
import com.unibox.mail.dto.response.SyncResponse;
import com.unibox.mail.security.CurrentUser;
import com.unibox.mail.service.InboxService;
import com.unibox.mail.service.InboxSyncService;
import com.unibox.mail.service.MessageService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/messages")
@Tag(name = "Messages")
public class MessageController {

    private final MessageService service;
    private final InboxService inboxService;
    private final InboxSyncService syncService;

    public MessageController(
            MessageService service, InboxService inboxService, InboxSyncService syncService) {
        this.service = service;
        this.inboxService = inboxService;
        this.syncService = syncService;
    }

    @GetMapping
    @Operation(
            operationId = "listInboxMessages",
            summary = "Unified inbox, newest first",
            description = "Filter on one account with accountId.")
    public PageResponse<InboxMessageSummary> inbox(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) UUID accountId,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return inboxService.list(CurrentUser.id(jwt), accountId, pageable);
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getInboxMessage", summary = "One received message")
    @ApiResponse(responseCode = "200", description = "The message")
    @ApiResponse(responseCode = "404", description = "Unknown message or message of another user")
    public InboxMessageDetail message(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return inboxService.get(CurrentUser.id(jwt), id);
    }

    @PatchMapping("/{id}")
    @Operation(operationId = "updateInboxMessage", summary = "Mark a message as read or unread")
    @ApiResponse(responseCode = "204", description = "Updated")
    public ResponseEntity<Void> update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateMessageRequest request) {
        inboxService.markSeen(CurrentUser.id(jwt), id, request.seen());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/sync")
    @Operation(
            operationId = "syncInbox",
            summary = "Fetch new messages now",
            description = "Errors are reported per account; other accounts are still synced.")
    public SyncResponse sync(@AuthenticationPrincipal Jwt jwt) {
        return syncService.syncUser(CurrentUser.id(jwt));
    }

    @PostMapping("/send")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "sendMessage", summary = "Send a message from one of the accounts")
    @ApiResponse(responseCode = "201", description = "Message sent")
    @ApiResponse(responseCode = "429", description = "Hourly sending quota reached")
    @ApiResponse(responseCode = "502", description = "The mail server refused the message")
    public SentMessageResponse send(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SendMessageRequest request) {
        return service.send(CurrentUser.id(jwt), request);
    }

    @GetMapping("/sent")
    @Operation(operationId = "listSentMessages", summary = "Messages sent, newest first")
    public PageResponse<SentMessageResponse> sent(
            @AuthenticationPrincipal Jwt jwt,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return service.sent(CurrentUser.id(jwt), pageable);
    }
}
