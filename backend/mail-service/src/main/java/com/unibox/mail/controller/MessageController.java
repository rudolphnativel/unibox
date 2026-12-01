package com.unibox.mail.controller;

import com.unibox.mail.dto.request.SendMessageRequest;
import com.unibox.mail.dto.response.PageResponse;
import com.unibox.mail.dto.response.SentMessageResponse;
import com.unibox.mail.security.CurrentUser;
import com.unibox.mail.service.MessageService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/messages")
@Tag(name = "Messages")
public class MessageController {

    private final MessageService service;

    public MessageController(MessageService service) {
        this.service = service;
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
