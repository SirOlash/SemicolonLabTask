package com.Semicolon.controllers;

import com.Semicolon.dto.request.TalentRegistrationRequest;
import com.Semicolon.dto.request.VerifyEmailRequest;
import com.Semicolon.dto.response.TalentRegistrationResponse;
import com.Semicolon.dto.response.VerifyEmailResponse;
import com.Semicolon.services.auth.RegistrationService;
import com.Semicolon.services.auth.VerificationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {
    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private VerificationService verificationService;

    @PostMapping("/v1/auth/signup")
    public ResponseEntity<TalentRegistrationResponse> signup(@Valid @RequestBody TalentRegistrationRequest req) {
        TalentRegistrationResponse resp = registrationService.register(req);

        if (resp.getMessage().equals("VERIFICATION_RESENT")) {
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(resp);
        } else {
            return ResponseEntity.status(HttpStatus.CREATED).body(resp);
        }
    }

    @PostMapping("/verify-email")
    public ResponseEntity<VerifyEmailResponse> verify(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody VerifyEmailRequest body) {

        if (authorization == null || !authorization.toLowerCase().startsWith("bearer ")) {
            return ResponseEntity.badRequest()
                    .body(new VerifyEmailResponse("Missing Authorization header with Bearer token"));
        }

        String token = authorization.substring(7).trim();
        verificationService.verifyTokenForEmail(token, body.getEmail());

        return ResponseEntity.ok(new VerifyEmailResponse("Email verified. You can now log in."));
    }
}
