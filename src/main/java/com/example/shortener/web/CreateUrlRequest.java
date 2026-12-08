package com.example.shortener.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUrlRequest(
        @NotBlank
        @Size(max = 2048)
        @Pattern(regexp = "^https?://.+", message = "must start with http:// or https://")
        String originalUrl,

        @Pattern(regexp = "^[A-Za-z0-9_-]{3,32}$",
                 message = "3-32 characters: letters, digits, '-' or '_'")
        String customAlias,

        @Min(1) @Max(3650)
        Integer expiresInDays
) {}
