package com.unibox.mail.service;

import com.unibox.mail.dto.response.SyncResponse;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnBooleanProperty("unibox.mail.sync.enabled")
public class InboxSyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(InboxSyncScheduler.class);

    private final InboxSyncService syncService;

    public InboxSyncScheduler(InboxSyncService syncService) {
        this.syncService = syncService;
    }

    @Scheduled(fixedDelayString = "${unibox.mail.sync.interval}", initialDelayString = "PT1M")
    @SchedulerLock(name = "inbox-sync", lockAtLeastFor = "PT30S")
    public void syncAllAccounts() {
        SyncResponse result = syncService.syncAll();
        log.info(
                "Inbox synchronisation: {} accounts, {} new messages, {} errors",
                result.accounts(),
                result.newMessages(),
                result.errors().size());
    }
}
