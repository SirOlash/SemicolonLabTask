package com.Semicolon.exceptions.api;


import org.springframework.http.HttpStatus;

public class InvalidCredentialsException extends ApiException{
    public InvalidCredentialsException() {
        super("INVALID_CREDENTIALS", "That didn't work. Check your details and try again", HttpStatus.UNAUTHORIZED);
    }
}


