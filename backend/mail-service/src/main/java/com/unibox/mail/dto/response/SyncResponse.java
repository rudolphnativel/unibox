package com.unibox.mail.dto.response;

import java.util.List;
import java.util.UUID;

public record SyncResponse(int accounts, int newMessages, List<SyncError> errors) {

    public record SyncError(UUID accountId, String error) {}
}
