package com.example.shortener.exception;

public class AliasTakenException extends RuntimeException {
    public AliasTakenException(String alias) {
        super("Alias is not available: " + alias);
    }
}
