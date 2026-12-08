package com.example.shortener.exception;

public class UrlExpiredException extends RuntimeException {
    public UrlExpiredException(String code) {
        super("Short link has expired: " + code);
    }
}
