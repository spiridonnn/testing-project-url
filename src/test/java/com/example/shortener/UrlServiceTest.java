package com.example.shortener;

import com.example.shortener.domain.UrlMapping;
import com.example.shortener.domain.UrlTarget;
import com.example.shortener.exception.AliasTakenException;
import com.example.shortener.exception.UrlExpiredException;
import com.example.shortener.repository.UrlRepository;
import com.example.shortener.service.ShortCodeGenerator;
import com.example.shortener.service.UrlLookup;
import com.example.shortener.service.UrlService;
import com.example.shortener.web.CreateUrlRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UrlServiceTest {

    @Mock UrlRepository repository;
    @Mock UrlLookup lookup;
    @Mock ShortCodeGenerator generator;

    UrlService service;

    @BeforeEach
    void setUp() {
        service = new UrlService(repository, lookup, generator);
    }

    @Test
    void createWithGeneratedCodeSavesMapping() {
        when(generator.generate()).thenReturn("abc1234");
        when(repository.existsByShortCode("abc1234")).thenReturn(false);
        when(repository.saveAndFlush(any(UrlMapping.class))).thenAnswer(i -> i.getArgument(0));

        UrlMapping result = service.create(new CreateUrlRequest("https://example.com", null, null));

        assertThat(result.getShortCode()).isEqualTo("abc1234");
        assertThat(result.getExpiresAt()).isNull();
    }

    @Test
    void createWithTakenAliasThrowsConflict() {
        when(repository.existsByShortCode("taken")).thenReturn(true);

        assertThatThrownBy(() ->
                service.create(new CreateUrlRequest("https://example.com", "taken", null)))
                .isInstanceOf(AliasTakenException.class);
    }

    @Test
    void createRetriesWhenGeneratedCodeCollides() {
        when(generator.generate()).thenReturn("dup0001", "free002");
        when(repository.existsByShortCode("dup0001")).thenReturn(true);
        when(repository.existsByShortCode("free002")).thenReturn(false);
        when(repository.saveAndFlush(any(UrlMapping.class))).thenAnswer(i -> i.getArgument(0));

        UrlMapping result = service.create(new CreateUrlRequest("https://example.com", null, null));

        assertThat(result.getShortCode()).isEqualTo("free002");
    }

    @Test
    void resolveReturnsUrlAndCountsClick() {
        when(lookup.find("abc1234")).thenReturn(new UrlTarget("https://example.com", null));

        String url = service.resolve("abc1234");

        assertThat(url).isEqualTo("https://example.com");
        verify(repository).incrementClicks("abc1234");
    }

    @Test
    void resolveExpiredLinkThrowsAndDoesNotCountClick() {
        Instant past = Instant.now().minus(1, ChronoUnit.DAYS);
        when(lookup.find("old0001")).thenReturn(new UrlTarget("https://example.com", past));

        assertThatThrownBy(() -> service.resolve("old0001"))
                .isInstanceOf(UrlExpiredException.class);
        verify(repository, never()).incrementClicks(any());
    }
}
