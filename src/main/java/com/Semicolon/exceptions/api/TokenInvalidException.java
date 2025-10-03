package com.Semicolon.exceptions.api;

import org.springframework.http.HttpStatus;

public class TokenInvalidException extends ApiException {
    public TokenInvalidException() {
        super("TOKEN_INVALID", "Verification token is invalid", HttpStatus.BAD_REQUEST);
    }
}
