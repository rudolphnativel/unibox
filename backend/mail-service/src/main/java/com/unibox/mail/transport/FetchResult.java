package com.unibox.mail.transport;

import java.util.List;

public record FetchResult(long uidValidity, long lastUid, List<FetchedMessage> messages) {}
