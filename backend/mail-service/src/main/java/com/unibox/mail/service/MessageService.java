package com.unibox.mail.service;

import com.unibox.mail.config.MailServiceProperties;
import com.unibox.mail.dto.request.SendMessageRequest;
import com.unibox.mail.dto.response.PageResponse;
import com.unibox.mail.dto.response.SentMessageResponse;
import com.unibox.mail.entity.MailAccount;
import com.unibox.mail.entity.SentMessage;
import com.unibox.mail.exception.QuotaExceededException;
import com.unibox.mail.mapper.SentMessageMapper;
import com.unibox.mail.repository.SentMessageRepository;
import com.unibox.mail.transport.MailConnector;
import com.unibox.mail.transport.OutgoingMessage;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class MessageService {

    private final MailAccountService accountService;
    private final SentMessageRepository sentMessages;
    private final SentMessageMapper mapper;
    private final MailConnector connector;
    private final MailServiceProperties properties;
    private final Clock clock;

    public MessageService(
            MailAccountService accountService,
            SentMessageRepository sentMessages,
            SentMessageMapper mapper,
            MailConnector connector,
            MailServiceProperties properties,
            Clock clock) {
        this.accountService = accountService;
        this.sentMessages = sentMessages;
        this.mapper = mapper;
        this.connector = connector;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public SentMessageResponse send(UUID userId, SendMessageRequest request) {
        Instant now = clock.instant();
        int quota = properties.sendQuotaPerHour();
        if (sentMessages.countByUserIdAndSentAtAfter(userId, now.minus(Duration.ofHours(1)))
                >= quota) {
            throw new QuotaExceededException(quota);
        }
        MailAccount account = accountService.find(userId, request.accountId());
        List<String> cc = request.cc() == null ? List.of() : request.cc();
        connector.send(
                accountService.smtpSettings(account),
                new OutgoingMessage(
                        account.getEmailAddress(),
                        account.getDisplayName(),
                        request.to(),
                        cc,
                        request.subject(),
                        request.body()));
        SentMessage saved =
                sentMessages.save(
                        new SentMessage(
                                userId,
                                account.getId(),
                                String.join(",", request.to()),
                                String.join(",", cc),
                                request.subject(),
                                now));
        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<SentMessageResponse> sent(UUID userId, Pageable pageable) {
        Page<SentMessage> page = sentMessages.findByUserIdOrderBySentAtDesc(userId, pageable);
        return new PageResponse<>(
                page.map(mapper::toResponse).getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
