package com.example.shortener.domain;

import java.io.Serializable;
import java.time.Instant;

/** Small, cacheable view of a mapping: everything needed to perform a redirect. */
public record UrlTarget(String originalUrl, Instant expiresAt) implements Serializable {

    public boolean isExpired() {
        return expiresAt != null && Instant.now().isAfter(expiresAt);
    }
}
