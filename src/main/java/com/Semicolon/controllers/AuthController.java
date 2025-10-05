package com.Semicolon.controllers;

import com.Semicolon.dto.request.*;
import com.Semicolon.dto.response.LoginResponse;
import com.Semicolon.dto.response.TalentRegistrationResponse;
import com.Semicolon.dto.response.VerifyEmailResponse;
import com.Semicolon.services.auth.LoginService;
import com.Semicolon.services.auth.LogoutService;
import com.Semicolon.services.auth.RegistrationService;
import com.Semicolon.services.auth.VerificationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/auth")
public class AuthController {
    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private LoginService loginService;

    @Autowired
    private LogoutService logoutService;

    @Autowired
    private VerificationService verificationService;

    @PostMapping("/signup")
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


    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest body) {
        LoginResponse resp = loginService.login(body);
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<LoginResponse> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        LoginResponse response = loginService.refresh(request.getRefreshToken());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request) {
        logoutService.logout(request.getSessionId());
        return ResponseEntity.noContent().build();
    }

}

