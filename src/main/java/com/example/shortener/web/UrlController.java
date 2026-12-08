package com.example.shortener.web;

import com.example.shortener.domain.UrlMapping;
import com.example.shortener.service.UrlService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
public class UrlController {

    private final UrlService service;
    private final String baseUrl;

    public UrlController(UrlService service, @Value("${app.base-url}") String baseUrl) {
        this.service = service;
        this.baseUrl = baseUrl;
    }

    @PostMapping("/api/urls")
    public ResponseEntity<UrlResponse> create(@Valid @RequestBody CreateUrlRequest request) {
        UrlMapping created = service.create(request);
        return ResponseEntity
                .created(URI.create(baseUrl + "/api/urls/" + created.getShortCode() + "/stats"))
                .body(toResponse(created));
    }

    @GetMapping("/api/urls/{code}/stats")
    public UrlResponse stats(@PathVariable String code) {
        return toResponse(service.stats(code));
    }

    @GetMapping("/{code:[A-Za-z0-9_-]{3,32}}")
    public ResponseEntity<Void> redirect(@PathVariable String code) {
        String target = service.resolve(code);
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, target)
                .build();
    }

    private UrlResponse toResponse(UrlMapping m) {
        return new UrlResponse(m.getShortCode(), baseUrl + "/" + m.getShortCode(),
                m.getOriginalUrl(), m.getCreatedAt(), m.getExpiresAt(), m.getClickCount());
    }
}
