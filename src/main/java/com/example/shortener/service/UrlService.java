package com.example.shortener.service;

import com.example.shortener.domain.UrlMapping;
import com.example.shortener.domain.UrlTarget;
import com.example.shortener.exception.AliasTakenException;
import com.example.shortener.exception.UrlExpiredException;
import com.example.shortener.exception.UrlNotFoundException;
import com.example.shortener.repository.UrlRepository;
import com.example.shortener.web.CreateUrlRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;

@Service
public class UrlService {

    private static final int MAX_ATTEMPTS = 5;
    private static final Set<String> RESERVED = Set.of("api", "swagger-ui", "v3", "actuator");

    private final UrlRepository repository;
    private final UrlLookup lookup;
    private final ShortCodeGenerator generator;

    public UrlService(UrlRepository repository, UrlLookup lookup, ShortCodeGenerator generator) {
        this.repository = repository;
        this.lookup = lookup;
        this.generator = generator;
    }

    @Transactional
    public UrlMapping create(CreateUrlRequest request) {
        Instant expiresAt = request.expiresInDays() == null
                ? null
                : Instant.now().plus(request.expiresInDays(), ChronoUnit.DAYS);

        boolean hasAlias = request.customAlias() != null && !request.customAlias().isBlank();
        if (hasAlias) {
            String alias = request.customAlias();
            if (RESERVED.contains(alias.toLowerCase()) || repository.existsByShortCode(alias)) {
                throw new AliasTakenException(alias);
            }
            return save(alias, request.originalUrl(), expiresAt);
        }

        // Random code + retry on collision. The UNIQUE constraint is the real safety net.
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            String code = generator.generate();
            if (!repository.existsByShortCode(code)) {
                try {
                    return save(code, request.originalUrl(), expiresAt);
                } catch (DataIntegrityViolationException collision) {
                    // another request grabbed this code first: try again
                }
            }
        }
        throw new IllegalStateException("Could not generate a unique short code");
    }

    /** Returns the original URL for a redirect and records the click. */
    @Transactional
    public String resolve(String code) {
        UrlTarget target = lookup.find(code);
        if (target.isExpired()) {
            throw new UrlExpiredException(code);
        }
        repository.incrementClicks(code);
        return target.originalUrl();
    }

    @Transactional(readOnly = true)
    public UrlMapping stats(String code) {
        return repository.findByShortCode(code).orElseThrow(() -> new UrlNotFoundException(code));
    }

    private UrlMapping save(String code, String url, Instant expiresAt) {
        try {
            return repository.saveAndFlush(new UrlMapping(code, url, expiresAt));
        } catch (DataIntegrityViolationException e) {
            throw e; // callers decide how to react
        }
    }
}
