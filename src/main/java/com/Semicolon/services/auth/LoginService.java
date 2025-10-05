package com.Semicolon.services.auth;

import com.Semicolon.data.models.AuthSession;
import com.Semicolon.data.models.RefreshToken;
import com.Semicolon.data.models.TalentUser;
import com.Semicolon.data.models.UserStatus;
import com.Semicolon.data.repositories.AuthSessionRepository;
import com.Semicolon.data.repositories.RefreshTokenRepository;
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
    private final RefreshTokenRepository refreshRepo;
    private final ConcurrentHashMap<String, Attempt> attempts = new ConcurrentHashMap<>();

    private static final int MAX_ATTEMPTS = 5;
    private static final int WINDOW_MINUTES = 15;
    private static final int LOCK_MINUTES = 15;
    private static final long SESSION_DAYS = 7L;
    private static final long REFRESH_DAYS = 30L;

    public LoginService(TalentUserRepository userRepo,
                        AuthSessionRepository sessionRepo,
                        RefreshTokenRepository refreshRepo) {
        this.userRepo = userRepo;
        this.sessionRepo = sessionRepo;
        this.refreshRepo = refreshRepo;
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

        String refreshToken = UUID.randomUUID().toString();
        Instant refreshExpires = Instant.now().plus(REFRESH_DAYS, ChronoUnit.DAYS);

        RefreshToken rt = new RefreshToken();
        rt.setToken(refreshToken);
        rt.setSession(s);
        rt.setExpiresAt(refreshExpires);
        rt.setRevoked(false);
        refreshRepo.save(rt);

        return new LoginResponse("Login successful", sessionId, refreshToken);
    }

    @Transactional
    public LoginResponse refresh(String providedRefreshToken) {
        RefreshToken existing = refreshRepo.findByToken(providedRefreshToken)
                .orElseThrow(InvalidCredentialsException::new);

        if (existing.isRevoked() || existing.getExpiresAt().isBefore(Instant.now())) {
            // either revoked or expired
            throw new InvalidCredentialsException();
        }

        // revoke the used refresh token
        existing.setRevoked(true);
        refreshRepo.save(existing);

        // rotate: issue new sessionId (update session) and new refresh token
        AuthSession session = existing.getSession();
        String newSessionId = UUID.randomUUID().toString();
        session.setSessionId(newSessionId);
        session.setExpiresAt(Instant.now().plus(SESSION_DAYS, ChronoUnit.DAYS));
        sessionRepo.save(session);

        String newRefreshToken = UUID.randomUUID().toString();
        RefreshToken rt = new RefreshToken();
        rt.setToken(newRefreshToken);
        rt.setSession(session);
        rt.setExpiresAt(Instant.now().plus(REFRESH_DAYS, ChronoUnit.DAYS));
        rt.setRevoked(false);
        refreshRepo.save(rt);

        return new LoginResponse("Token refreshed", newSessionId, newRefreshToken);
    }

//    Logout: revoke session and any refresh tokens tied to the session.
    @Transactional
    public void logoutBySessionId(String sessionId) {
        Optional<AuthSession> sOpt = sessionRepo.findBySessionId(sessionId);
        if (sOpt.isPresent()) {
            AuthSession s = sOpt.get();
            s.setRevoked(true);
            sessionRepo.save(s);
            // revoke all refresh tokens for that session
            refreshRepo.findAll().stream()
                    .filter(r -> r.getSession().getId().equals(s.getId()))
                    .forEach(r -> { r.setRevoked(true); refreshRepo.save(r); });
        }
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
