package com.Semicolon.services.auth;

import com.Semicolon.data.models.AuthSession;
import com.Semicolon.data.repositories.AuthSessionRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class LogoutService {

    @Autowired
    private AuthSessionRepository sessionRepo;

    @Transactional
    public void logout(String sessionId) {
        AuthSession s = sessionRepo.findBySessionId(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("session not found"));
        s.setRevoked(true);
        sessionRepo.save(s);
    }
}
