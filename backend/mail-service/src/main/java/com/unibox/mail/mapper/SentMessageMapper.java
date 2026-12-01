package com.unibox.mail.mapper;

import com.unibox.mail.dto.response.SentMessageResponse;
import com.unibox.mail.entity.SentMessage;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.Arrays;
import java.util.List;

@Mapper
public interface SentMessageMapper {

    @Mapping(target = "to", source = "toAddresses", qualifiedByName = "split")
    @Mapping(target = "cc", source = "ccAddresses", qualifiedByName = "split")
    SentMessageResponse toResponse(SentMessage message);

    @Named("split")
    default List<String> split(String addresses) {
        return addresses == null || addresses.isBlank()
                ? List.of()
                : Arrays.stream(addresses.split(",")).map(String::trim).toList();
    }
}
