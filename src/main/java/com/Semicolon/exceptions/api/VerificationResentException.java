package com.Semicolon.exceptions.api;

import org.springframework.http.HttpStatus;

public class VerificationResentException extends ApiException {
    public VerificationResentException() {
        super("VERIFICATION_RESENT", "Verification token resent", HttpStatus.ACCEPTED);
    }
}
