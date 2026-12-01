package com.unibox.mail.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/** Line breaks are refused in the subject: they would let a caller inject mail headers. */
public record SendMessageRequest(
        @NotNull UUID accountId,
        @NotEmpty @Size(min = 1, max = 20) List<@NotBlank @Email @Size(max = 254) String> to,
        @Size(max = 20) List<@NotBlank @Email @Size(max = 254) String> cc,
        @NotBlank @Size(max = 255) @Pattern(regexp = "[^\\r\\n]*") String subject,
        @NotNull @Size(max = 100_000) String body) {}
