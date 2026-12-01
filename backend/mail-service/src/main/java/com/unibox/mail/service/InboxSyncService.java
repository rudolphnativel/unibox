package com.unibox.mail.service;

import com.unibox.mail.config.SyncProperties;
import com.unibox.mail.dto.response.SyncResponse;
import com.unibox.mail.dto.response.SyncResponse.SyncError;
import com.unibox.mail.entity.MailAccount;
import com.unibox.mail.exception.ApiException;
import com.unibox.mail.repository.MailAccountRepository;
import com.unibox.mail.transport.FetchResult;
import com.unibox.mail.transport.MailConnector;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Copies new inbox messages. Network calls run outside any transaction; one failing account never
 * stops the others.
 */
@Service
public class InboxSyncService {

    private static final Logger log = LoggerFactory.getLogger(InboxSyncService.class);

    private final MailAccountRepository accounts;
    private final MailAccountService accountService;
    private final MailConnector connector;
    private final InboxWriter writer;
    private final SyncProperties properties;

    public InboxSyncService(
            MailAccountRepository accounts,
            MailAccountService accountService,
            MailConnector connector,
            InboxWriter writer,
            SyncProperties properties) {
        this.accounts = accounts;
        this.accountService = accountService;
        this.connector = connector;
        this.writer = writer;
        this.properties = properties;
    }

    public SyncResponse syncUser(UUID userId) {
        return sync(accounts.findByUserIdOrderByLabelAsc(userId));
    }

    public SyncResponse syncAll() {
        return sync(accounts.findAll());
    }

    private SyncResponse sync(List<MailAccount> toSync) {
        int added = 0;
        List<SyncError> errors = new ArrayList<>();
        for (MailAccount account : toSync) {
            try {
                FetchResult result =
                        connector.fetchInbox(
                                accountService.imapSettings(account),
                                account.getUidValidity(),
                                account.getLastUid(),
                                properties.batchSize());
                added += writer.store(account.getId(), result);
            } catch (ApiException exception) {
                errors.add(new SyncError(account.getId(), exception.getMessage()));
            } catch (RuntimeException exception) {
                log.warn("Synchronisation of account {} failed", account.getId(), exception);
                errors.add(new SyncError(account.getId(), "Unexpected error."));
            }
        }
        return new SyncResponse(toSync.size(), added, errors);
    }
}
