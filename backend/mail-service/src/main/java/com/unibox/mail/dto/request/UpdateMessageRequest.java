package com.unibox.mail.dto.request;

import jakarta.validation.constraints.NotNull;

public record UpdateMessageRequest(@NotNull Boolean seen) {}
