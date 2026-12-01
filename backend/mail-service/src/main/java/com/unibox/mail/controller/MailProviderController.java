package com.unibox.mail.controller;

import com.unibox.mail.dto.response.MailProviderResponse;
import com.unibox.mail.service.ProviderCatalog;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/mail-providers")
@Tag(name = "Mail accounts")
public class MailProviderController {

    private final ProviderCatalog catalog;

    public MailProviderController(ProviderCatalog catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    @Operation(operationId = "listMailProviders", summary = "Preset settings of common providers")
    public List<MailProviderResponse> list() {
        return catalog.all();
    }
}
