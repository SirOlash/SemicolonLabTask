package com.Semicolon.exceptions.api;

import lombok.Data;
import org.springframework.http.HttpStatus;

@Data
public class ApiException extends RuntimeException{
    private final String code;
    private final HttpStatus status;
    private final Object details;

    public ApiException(String code,String message, HttpStatus status) {
       this(code,message,status,null);
    }

    public ApiException(String code, String message, HttpStatus status, Object details) {
        super(message);
        this.code = code;
        this.status = status;
        this.details = details;
    }
}
