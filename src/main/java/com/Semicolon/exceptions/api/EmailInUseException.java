package com.Semicolon.exceptions.api;

import org.springframework.http.HttpStatus;

public class EmailInUseException extends ApiException{
    public EmailInUseException() {
        super("EMAIL_IN_USE","Email already registered", HttpStatus.CONFLICT);
    }
}
