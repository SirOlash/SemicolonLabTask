package com.Semicolon.exceptions.api;

import org.springframework.http.HttpStatus;

public class EmailNotVerifiedException extends ApiException{
        public EmailNotVerifiedException() {
            super("EMAIL_NOT_VERIFIED", "Email not verified. Check your inbox.", HttpStatus.FORBIDDEN);
        }

}
