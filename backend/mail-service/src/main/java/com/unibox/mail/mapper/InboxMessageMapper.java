package com.unibox.mail.mapper;

import com.unibox.mail.dto.response.InboxMessageDetail;
import com.unibox.mail.dto.response.InboxMessageSummary;
import com.unibox.mail.entity.InboxMessage;
import com.unibox.mail.transport.FetchedMessage;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface InboxMessageMapper {

    InboxMessageSummary toSummary(InboxMessage message);

    InboxMessageDetail toDetail(InboxMessage message);

    /** Ownership, numbering, preview and the sanitised HTML are set by the service. */
    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "accountId", ignore = true)
    @Mapping(target = "uidValidity", ignore = true)
    @Mapping(target = "preview", ignore = true)
    @Mapping(target = "htmlBody", ignore = true)
    @Mapping(target = "seen", ignore = true)
    InboxMessage toEntity(FetchedMessage fetched);
}
