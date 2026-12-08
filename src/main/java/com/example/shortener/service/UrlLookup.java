package com.example.shortener.service;

import com.example.shortener.domain.UrlTarget;
import com.example.shortener.exception.UrlNotFoundException;
import com.example.shortener.repository.UrlRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

/**
 * Kept as a separate bean on purpose: Spring's @Cacheable works through a proxy,
 * so it would be skipped if UrlService called its own method.
 */
@Component
public class UrlLookup {

    private final UrlRepository repository;

    public UrlLookup(UrlRepository repository) {
        this.repository = repository;
    }

    @Cacheable(cacheNames = "urls", key = "#code")
    public UrlTarget find(String code) {
        return repository.findByShortCode(code)
                .map(u -> new UrlTarget(u.getOriginalUrl(), u.getExpiresAt()))
                .orElseThrow(() -> new UrlNotFoundException(code));
    }
}
