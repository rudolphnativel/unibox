package com.unibox.mail.dto.response;

import java.util.List;

/** Stable page format for the API, instead of serialising Spring Data's Page. */
public record PageResponse<T>(
        List<T> content, int page, int size, long totalElements, int totalPages) {}
