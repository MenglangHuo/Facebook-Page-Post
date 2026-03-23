package com.facebook.poster.dto.request;

import jakarta.validation.constraints.NotBlank;

public record PartnerRequest(
        @NotBlank(message = "Partner name must not be blank")
        String name,

        @NotBlank(message = "Facebook Page ID must not be blank")
        String facebookPageId,

        @NotBlank(message = "Access Token must not be blank")
        String accessToken
) {}
