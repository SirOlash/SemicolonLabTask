package com.Semicolon.services.auth;

import com.Semicolon.data.models.AuthSession;
import com.Semicolon.data.models.TalentUser;
import com.Semicolon.data.models.UserStatus;
import com.Semicolon.data.repositories.AuthSessionRepository;
import com.Semicolon.data.repositories.TalentUserRepository;
import com.Semicolon.dto.request.LoginRequest;
import com.Semicolon.dto.response.LoginResponse;
import com.Semicolon.exceptions.api.EmailNotVerifiedException;
import com.Semicolon.exceptions.api.InvalidCredentialsException;
import com.Semicolon.exceptions.api.RateLimitedException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginService {
    private final TalentUserRepository userRepo;
    private final AuthSessionRepository sessionRepo;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private final ConcurrentHashMap<String, Attempt> attempts = new ConcurrentHashMap<>();

    private static final int MAX_ATTEMPTS = 5;
    private static final int WINDOW_MINUTES = 15;
    private static final int LOCK_MINUTES = 15;
    private static final long SESSION_DAYS = 7L;

    public LoginService(TalentUserRepository userRepo, AuthSessionRepository sessionRepo) {
        this.userRepo = userRepo;
        this.sessionRepo = sessionRepo;
    }

    @Transactional
    public LoginResponse login(LoginRequest req) {
        String emailKey = req.getEmail().toLowerCase();

        if (isBlocked(emailKey)) {
            throw new RateLimitedException();
        }

        Optional<TalentUser> optUser = userRepo.findByEmail(emailKey);
        if (optUser.isEmpty()) {
            recordFailedAttempt(emailKey);
            throw new InvalidCredentialsException();
        }
        TalentUser user = optUser.get();

        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            recordFailedAttempt(emailKey);
            throw new InvalidCredentialsException();
        }

        if (user.getStatus() != UserStatus.VERIFIED) {
            // Do NOT count this as a failed credential attempt (business choice)
            throw new EmailNotVerifiedException();
        }

        clearAttempts(emailKey);

        String sessionId = UUID.randomUUID().toString();
        Instant expires = Instant.now().plus(SESSION_DAYS, ChronoUnit.DAYS);

        AuthSession s = new AuthSession();
        s.setSessionId(sessionId);
        s.setUser(user);
        s.setExpiresAt(expires);
        s.setRevoked(false);

        sessionRepo.save(s);

        return new LoginResponse("Login successful", sessionId);
    }

    /* -------------------- attempt helper methods -------------------- */

    private boolean isBlocked(String email) {
        Attempt a = attempts.get(email);
        if (a == null) return false;
        Instant now = Instant.now();
        // If currently locked
        if (a.lockedUntil != null && now.isBefore(a.lockedUntil)) return true;
        // Otherwise, if window expired, clear
        if (now.isAfter(a.windowStart.plus(WINDOW_MINUTES, ChronoUnit.MINUTES))) {
            attempts.remove(email);
            return false;
        }
        return false;
    }

    private void recordFailedAttempt(String email) {
        Instant now = Instant.now();
        attempts.compute(email, (k, a) -> {
            if (a == null) return new Attempt(1, now, null);
            // if window expired -> reset
            if (now.isAfter(a.windowStart.plus(WINDOW_MINUTES, ChronoUnit.MINUTES))) {
                return new Attempt(1, now, null);
            }
            int newCount = a.count + 1;
            Instant lockedUntil = a.lockedUntil;
            if (newCount >= MAX_ATTEMPTS) {
                lockedUntil = now.plus(LOCK_MINUTES, ChronoUnit.MINUTES);
            }
            return new Attempt(newCount, a.windowStart, lockedUntil);
        });
    }

    private void clearAttempts(String email) {
        attempts.remove(email);
    }

    private static class Attempt {
        final int count;
        final Instant windowStart;
        final Instant lockedUntil;
        Attempt(int count, Instant windowStart, Instant lockedUntil) {
            this.count = count;
            this.windowStart = windowStart;
            this.lockedUntil = lockedUntil;
        }
    }
}
