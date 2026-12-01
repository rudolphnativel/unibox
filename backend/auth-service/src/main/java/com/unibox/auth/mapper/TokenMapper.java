package com.unibox.auth.mapper;

import com.unibox.auth.dto.internal.IssuedTokens;
import com.unibox.auth.dto.response.TokenResponse;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface TokenMapper {

    @Mapping(target = "tokenType", constant = "Bearer")
    @Mapping(target = "expiresIn", source = "accessTokenExpiresIn")
    TokenResponse toResponse(IssuedTokens tokens);
}
