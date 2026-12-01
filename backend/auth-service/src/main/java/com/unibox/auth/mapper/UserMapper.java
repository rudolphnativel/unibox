package com.unibox.auth.mapper;

import com.unibox.auth.dto.request.RegisterRequest;
import com.unibox.auth.dto.response.UserResponse;
import com.unibox.auth.entity.User;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.Locale;

@Mapper
public interface UserMapper {

    /** The password is hashed by the service, never copied by the mapper. */
    @Mapping(target = "email", source = "email", qualifiedByName = "normalizeEmail")
    @Mapping(target = "passwordHash", ignore = true)
    User toEntity(RegisterRequest request);

    UserResponse toResponse(User user);

    @Named("normalizeEmail")
    default String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
