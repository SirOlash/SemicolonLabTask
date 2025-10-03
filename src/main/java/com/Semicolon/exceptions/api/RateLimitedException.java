package com.Semicolon.exceptions.api;

import org.springframework.http.HttpStatus;

public class RateLimitedException extends ApiException{
    public RateLimitedException() {
        super("RATE_LIMITED", "Too many login attempts. Try again later.", HttpStatus.TOO_MANY_REQUESTS);
    }
}
