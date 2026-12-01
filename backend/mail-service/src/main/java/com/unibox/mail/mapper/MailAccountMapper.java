package com.unibox.mail.mapper;

import com.unibox.mail.dto.request.MailAccountRequest;
import com.unibox.mail.dto.response.MailAccountResponse;
import com.unibox.mail.entity.MailAccount;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;

import java.util.Locale;

/** Owner, password and sync state are set by the service, never copied from a request. */
@Mapper
public interface MailAccountMapper {

    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "encryptedPassword", ignore = true)
    @Mapping(target = "lastSyncAt", ignore = true)
    @Mapping(target = "emailAddress", qualifiedByName = "normalize")
    @Mapping(target = "smtpHost", qualifiedByName = "normalize")
    @Mapping(target = "imapHost", qualifiedByName = "normalize")
    MailAccount toEntity(MailAccountRequest request);

    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "encryptedPassword", ignore = true)
    @Mapping(target = "lastSyncAt", ignore = true)
    @Mapping(target = "emailAddress", qualifiedByName = "normalize")
    @Mapping(target = "smtpHost", qualifiedByName = "normalize")
    @Mapping(target = "imapHost", qualifiedByName = "normalize")
    void update(MailAccountRequest request, @MappingTarget MailAccount account);

    MailAccountResponse toResponse(MailAccount account);

    @Named("normalize")
    default String normalize(String value) {
        return value == null ? null : value.trim().toLowerCase(Locale.ROOT);
    }
}
