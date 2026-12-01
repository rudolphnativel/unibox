package com.unibox.mail.service;

import com.unibox.mail.dto.response.InboxMessageDetail;
import com.unibox.mail.dto.response.InboxMessageSummary;
import com.unibox.mail.dto.response.PageResponse;
import com.unibox.mail.entity.InboxMessage;
import com.unibox.mail.exception.MessageNotFoundException;
import com.unibox.mail.mapper.InboxMessageMapper;
import com.unibox.mail.repository.InboxMessageRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class InboxService {

    private final InboxMessageRepository messages;
    private final InboxMessageMapper mapper;

    public InboxService(InboxMessageRepository messages, InboxMessageMapper mapper) {
        this.messages = messages;
        this.mapper = mapper;
    }

    /** Unified inbox when no account is given, otherwise the inbox of that account only. */
    @Transactional(readOnly = true)
    public PageResponse<InboxMessageSummary> list(UUID userId, UUID accountId, Pageable pageable) {
        Page<InboxMessage> page =
                accountId == null
                        ? messages.findByUserIdOrderByReceivedAtDesc(userId, pageable)
                        : messages.findByUserIdAndAccountIdOrderByReceivedAtDesc(
                                userId, accountId, pageable);
        return new PageResponse<>(
                page.map(mapper::toSummary).getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }

    @Transactional(readOnly = true)
    public InboxMessageDetail get(UUID userId, UUID messageId) {
        return mapper.toDetail(find(userId, messageId));
    }

    /** Read state is kept in Unibox; the mailbox on the server is opened read-only. */
    @Transactional
    public void markSeen(UUID userId, UUID messageId, boolean seen) {
        find(userId, messageId).setSeen(seen);
    }

    private InboxMessage find(UUID userId, UUID messageId) {
        return messages.findByIdAndUserId(messageId, userId)
                .orElseThrow(MessageNotFoundException::new);
    }
}
