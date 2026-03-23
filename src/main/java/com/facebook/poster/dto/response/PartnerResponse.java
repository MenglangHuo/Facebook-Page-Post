package com.facebook.poster.dto.response;

import lombok.Builder;

import java.time.LocalDateTime;

@Builder
public record PartnerResponse(
        Long id,
        String name,
        String facebookPageId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
