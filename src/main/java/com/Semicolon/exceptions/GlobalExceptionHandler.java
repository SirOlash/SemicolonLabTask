package com.Semicolon.exceptions;

import com.Semicolon.api.ErrorEnvelope;
import com.Semicolon.api.ErrorPayload;
import com.Semicolon.api.FieldDetail;
import com.Semicolon.exceptions.api.ApiException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorEnvelope> handleApi(ApiException ex) {
        String trace = "req_" + UUID.randomUUID();
//        List<FieldDetail> details = null;
//        if (ex.getDetails() instanceof List) {
//            details = (List<FieldDetail>) ex.getDetails();
//        }

        ErrorPayload payload = new ErrorPayload(
                ex.getCode(),
                ex.getMessage(),
                ex.getDetails(),
                trace
        );
        return ResponseEntity.status(ex.getStatus()).body(new ErrorEnvelope(payload));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorEnvelope> handleValidation(MethodArgumentNotValidException ex) {
        List<FieldDetail> details = ex.getBindingResult().getFieldErrors()
                .stream()
                .map(fe -> new FieldDetail(fe.getField(), fe.getDefaultMessage()))
                .collect(Collectors.toList());

        String trace = "req_" + UUID.randomUUID().toString();
        ErrorPayload payload = new ErrorPayload("INVALID_REQUEST", "Validation failed", details, trace);
        return ResponseEntity.badRequest().body(new ErrorEnvelope(payload));
    }
}
