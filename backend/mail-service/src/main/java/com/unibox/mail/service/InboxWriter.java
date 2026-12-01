package com.unibox.mail.service;

import com.unibox.mail.entity.InboxMessage;
import com.unibox.mail.entity.MailAccount;
import com.unibox.mail.mapper.InboxMessageMapper;
import com.unibox.mail.repository.InboxMessageRepository;
import com.unibox.mail.repository.MailAccountRepository;
import com.unibox.mail.security.HtmlSanitizer;
import com.unibox.mail.transport.FetchResult;
import com.unibox.mail.transport.FetchedMessage;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

/** Stores what a synchronisation read, in one short transaction after the network work. */
@Service
public class InboxWriter {

    private static final int PREVIEW_LENGTH = 200;

    private final MailAccountRepository accounts;
    private final InboxMessageRepository messages;
    private final InboxMessageMapper mapper;
    private final HtmlSanitizer sanitizer;
    private final Clock clock;

    public InboxWriter(
            MailAccountRepository accounts,
            InboxMessageRepository messages,
            InboxMessageMapper mapper,
            HtmlSanitizer sanitizer,
            Clock clock) {
        this.accounts = accounts;
        this.messages = messages;
        this.mapper = mapper;
        this.sanitizer = sanitizer;
        this.clock = clock;
    }

    /** Returns the number of new messages; already stored ones are skipped. */
    @Transactional
    public int store(UUID accountId, FetchResult result) {
        MailAccount account = accounts.findById(accountId).orElse(null);
        if (account == null) {
            return 0;
        }
        int added = 0;
        for (FetchedMessage fetched : result.messages()) {
            if (messages.existsByAccountIdAndUidValidityAndUid(
                    accountId, result.uidValidity(), fetched.uid())) {
                continue;
            }
            InboxMessage message = mapper.toEntity(fetched);
            message.setUserId(account.getUserId());
            message.setAccountId(accountId);
            message.setUidValidity(result.uidValidity());
            message.setHtmlBody(sanitizer.sanitize(fetched.rawHtmlBody()));
            message.setPreview(preview(fetched.textBody()));
            messages.save(message);
            added++;
        }
        account.recordSync(result.uidValidity(), result.lastUid(), clock.instant());
        return added;
    }

    private static String preview(String text) {
        if (text == null) {
            return null;
        }
        String flat = text.replaceAll("\\s+", " ").strip();
        return flat.length() <= PREVIEW_LENGTH ? flat : flat.substring(0, PREVIEW_LENGTH);
    }
}
