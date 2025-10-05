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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

    @Mock
    private TalentUserRepository userRepo;

    @Mock
    private AuthSessionRepository sessionRepo;

    @Mock
    private RefreshTokenRepository refreshRepo;

    private LoginService loginService;
    private BCryptPasswordEncoder encoder;

    @BeforeEach
    void setUp() {
        // instantiate service (it creates its own BCryptPasswordEncoder internally)
        loginService = new LoginService(userRepo, sessionRepo, refreshRepo);
        // use the same encoder to produce hashes that the service can match against
        encoder = new BCryptPasswordEncoder();
    }

    @Test
    void login_success_createsSessionAndRefreshToken() {
        // arrange
        String email = "alice@example.com";
        String raw = "Passw0rd!";
        TalentUser user = new TalentUser(email, encoder.encode(raw));
        user.setStatus(UserStatus.VERIFIED);

        when(userRepo.findByEmail(email)).thenReturn(Optional.of(user));

        ArgumentCaptor<AuthSession> sessionCaptor = ArgumentCaptor.forClass(AuthSession.class);
        ArgumentCaptor<RefreshToken> refreshCaptor = ArgumentCaptor.forClass(RefreshToken.class);

        // act
        LoginResponse resp = loginService.login(new LoginRequest(email, raw));

        // assert
        assertNotNull(resp);
        assertEquals("Login successful", resp.getMessage());
        assertNotNull(resp.getAccessToken());
        assertNotNull(resp.getRefreshToken());

        verify(sessionRepo, times(1)).save(sessionCaptor.capture());
        AuthSession savedSession = sessionCaptor.getValue();
        assertEquals(savedSession.getSessionId(), resp.getAccessToken());
        assertFalse(savedSession.isRevoked());
        assertNotNull(savedSession.getUser());
        assertEquals(email, savedSession.getUser().getEmail());

        verify(refreshRepo, times(1)).save(refreshCaptor.capture());
        RefreshToken savedRefresh = refreshCaptor.getValue();
        assertEquals(savedRefresh.getToken(), resp.getRefreshToken());
        assertFalse(savedRefresh.isRevoked());
        assertEquals(savedRefresh.getSession(), savedSession);
    }

    @Test
    void login_invalidEmail_throwsInvalidCredentials() {
        // arrange
        String email = "missing@example.com";
        when(userRepo.findByEmail(email)).thenReturn(Optional.empty());

        // act & assert
        assertThrows(InvalidCredentialsException.class,
                () -> loginService.login(new LoginRequest(email, "whatever")));

        verify(sessionRepo, never()).save(any());
        verify(refreshRepo, never()).save(any());
    }

    @Test
    void login_wrongPassword_throwsInvalidCredentials() {
        // arrange
        String email = "bob@example.com";
        TalentUser user = new TalentUser(email, encoder.encode("CorrectPass!"));
        user.setStatus(UserStatus.VERIFIED);
        when(userRepo.findByEmail(email)).thenReturn(Optional.of(user));

        // act & assert
        assertThrows(InvalidCredentialsException.class,
                () -> loginService.login(new LoginRequest(email, "WrongPass!")));

        verify(sessionRepo, never()).save(any());
        verify(refreshRepo, never()).save(any());
    }

    @Test
    void login_unverified_throwsEmailNotVerified() {
        // arrange
        String email = "pending@example.com";
        TalentUser user = new TalentUser(email, encoder.encode("pw"));
        user.setStatus(UserStatus.PENDING);
        when(userRepo.findByEmail(email)).thenReturn(Optional.of(user));

        // act & assert
        assertThrows(EmailNotVerifiedException.class,
                () -> loginService.login(new LoginRequest(email, "pw")));

        verify(sessionRepo, never()).save(any());
        verify(refreshRepo, never()).save(any());
    }

    @Test
    void login_rateLimited_throwsRateLimited() throws Exception {
        // arrange
        String email = "rate@example.com";

        // create an Attempt instance reflectively and put it into the private attempts map
        Class<?>[] innerClasses = LoginService.class.getDeclaredClasses();
        Class<?> attemptClass = null;
        for (Class<?> c : innerClasses) {
            if (c.getSimpleName().equals("Attempt")) {
                attemptClass = c;
                break;
            }
        }
        assertNotNull(attemptClass, "Attempt inner class not found");

        Constructor<?> cons = attemptClass.getDeclaredConstructor(int.class, Instant.class, Instant.class);
        cons.setAccessible(true);

        Instant now = Instant.now();
        Object lockedAttempt = cons.newInstance(5, now.minus(1, ChronoUnit.MINUTES), now.plus(10, ChronoUnit.MINUTES));

        Field attemptsField = LoginService.class.getDeclaredField("attempts");
        attemptsField.setAccessible(true);
        @SuppressWarnings("unchecked")
        ConcurrentHashMap<String, Object> map = (ConcurrentHashMap<String, Object>) attemptsField.get(loginService);
        map.put(email, lockedAttempt);

        // act & assert
        assertThrows(RateLimitedException.class,
                () -> loginService.login(new LoginRequest(email, "pw")));

        verify(sessionRepo, never()).save(any());
        verify(refreshRepo, never()).save(any());
    }

    @Test
    void refresh_success_rotatesTokens() {
        // arrange
        String oldRefresh = "old-refresh-token";
        String sessionId = "sess-123";
        TalentUser user = new TalentUser("u@example.com", encoder.encode("pw"));
        user.setStatus(UserStatus.VERIFIED);

        AuthSession session = new AuthSession();
        session.setId(UUID.randomUUID());
        session.setSessionId(sessionId);
        session.setUser(user);
        session.setRevoked(false);
        session.setExpiresAt(Instant.now().plus(1, ChronoUnit.DAYS));

        RefreshToken existing = new RefreshToken();
        existing.setId(UUID.randomUUID());
        existing.setToken(oldRefresh);
        existing.setSession(session);
        existing.setExpiresAt(Instant.now().plus(1, ChronoUnit.DAYS));
        existing.setRevoked(false);

        when(refreshRepo.findByToken(oldRefresh)).thenReturn(Optional.of(existing));

        ArgumentCaptor<RefreshToken> refreshCaptor = ArgumentCaptor.forClass(RefreshToken.class);
        ArgumentCaptor<AuthSession> sessionCaptor = ArgumentCaptor.forClass(AuthSession.class);

        // act
        LoginResponse resp = loginService.refresh(oldRefresh);

        // assert
        assertNotNull(resp);
        assertEquals("Token refreshed", resp.getMessage());
        assertNotNull(resp.getAccessToken());
        assertNotNull(resp.getRefreshToken());
        assertNotEquals(oldRefresh, resp.getRefreshToken());
        assertNotEquals(sessionId, resp.getAccessToken());

        // verify old refresh revoked saved
        verify(refreshRepo, atLeastOnce()).save(refreshCaptor.capture());
        List<RefreshToken> savedRefreshes = refreshCaptor.getAllValues();
        // ensure one of the saved refresh tokens is the revoked existing one
        boolean foundRevokedExisting = savedRefreshes.stream()
                .anyMatch(rt -> rt.getToken().equals(oldRefresh) && rt.isRevoked());
        assertTrue(foundRevokedExisting, "existing refresh token should be revoked and saved");

        // verify session was updated
        verify(sessionRepo, times(1)).save(sessionCaptor.capture());
        AuthSession updatedSession = sessionCaptor.getValue();
        assertEquals(updatedSession.getSessionId(), resp.getAccessToken());

        // new refresh token saved (one of savedRefreshes should be the new token)
        boolean foundNewRefresh = savedRefreshes.stream()
                .anyMatch(rt -> rt.getToken().equals(resp.getRefreshToken()) && !rt.isRevoked());
        assertTrue(foundNewRefresh, "new refresh token should be saved and active");
    }

    @Test
    void refresh_unknownToken_throwsInvalidCredentials() {
        // arrange
        String unknown = "no-such-token";
        when(refreshRepo.findByToken(unknown)).thenReturn(Optional.empty());

        // act & assert
        assertThrows(InvalidCredentialsException.class, () -> loginService.refresh(unknown));
    }

    @Test
    void logoutBySessionId_revokesSessionAndTokens() {
        // arrange
        String sid = "sess-logout";
        TalentUser user = new TalentUser("x@y.com", encoder.encode("pw"));
        user.setStatus(UserStatus.VERIFIED);

        AuthSession s = new AuthSession();
        s.setId(UUID.randomUUID());
        s.setSessionId(sid);
        s.setUser(user);
        s.setRevoked(false);

        RefreshToken r1 = new RefreshToken();
        r1.setId(UUID.randomUUID());
        r1.setToken("r1");
        r1.setSession(s);
        r1.setRevoked(false);

        RefreshToken r2 = new RefreshToken();
        r2.setId(UUID.randomUUID());
        r2.setToken("r2");
        r2.setSession(s);
        r2.setRevoked(false);

        when(sessionRepo.findBySessionId(sid)).thenReturn(Optional.of(s));
        // make refreshRepo.findAll return these tokens
        when(refreshRepo.findAll()).thenReturn(List.of(r1, r2));

        // act
        loginService.logoutBySessionId(sid);

        // assert
        assertTrue(s.isRevoked());
        // both refresh tokens should be revoked
        assertTrue(r1.isRevoked());
        assertTrue(r2.isRevoked());

        verify(sessionRepo, times(1)).save(s);
        // saved refresh tokens at least twice (for both revocations)
        verify(refreshRepo, atLeast(2)).save(any(RefreshToken.class));
    }
}
