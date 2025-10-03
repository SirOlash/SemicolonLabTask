package com.Semicolon.exceptions.api;

import org.springframework.http.HttpStatus;

public class TokenUsedException extends ApiException {
    public TokenUsedException() {
        super("TOKEN_ALREADY_USED", "Verification token has already been used, Re-register to get a new token", HttpStatus.BAD_REQUEST);
    }
}
