package com.Semicolon.services.auth;

import com.Semicolon.data.models.TalentUser;
import com.Semicolon.data.models.UserStatus;
import com.Semicolon.data.models.VerificationToken;
import com.Semicolon.data.repositories.TalentUserRepository;
import com.Semicolon.data.repositories.VerificationTokenRepository;
import com.Semicolon.dto.request.TalentRegistrationRequest;
import com.Semicolon.dto.response.TalentRegistrationResponse;
import com.Semicolon.exceptions.api.EmailInUseException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    @Mock
    private TalentUserRepository userRepo;

    @Mock
    private VerificationTokenRepository tokenRepo;

    @InjectMocks
    private RegistrationService registrationService;

    @Test
    void register_newUser_createsUserAndToken() {
        String email = "new@example.com";
        String password = "Secret123!";
        TalentRegistrationRequest req = new TalentRegistrationRequest(email, password);

        when(userRepo.findByEmail(email)).thenReturn(Optional.empty());

        doAnswer(invocation -> {
            TalentUser arg = invocation.getArgument(0);
            arg.setId(UUID.randomUUID());
            return arg;
        }).when(userRepo).save(any(TalentUser.class));

        ArgumentCaptor<VerificationToken> tokenCaptor = ArgumentCaptor.forClass(VerificationToken.class);


        TalentRegistrationResponse resp = registrationService.register(req);

        // assert user saved
        verify(userRepo, times(1)).save(any(TalentUser.class));

        // assert token was saved and returned token equals saved token
        verify(tokenRepo, times(1)).save(tokenCaptor.capture());
        VerificationToken savedToken = tokenCaptor.getValue();

        assertNotNull(savedToken.getToken(), "Verification token should be generated");
        assertNotNull(savedToken.getUser(), "Token must reference a user");
        assertEquals(email, savedToken.getUser().getEmail(), "Token user email should match");

        assertNotNull(resp);
        assertNotNull(resp.getToken(), "Response must contain token (dev-mode)");
        assertEquals(savedToken.getToken(), resp.getToken(), "Returned token should equal saved token");

        // password should be hashed (should not equal raw)
        ArgumentCaptor<TalentUser> userCaptor = ArgumentCaptor.forClass(TalentUser.class);
        verify(userRepo).save(userCaptor.capture());
        TalentUser savedUser = userCaptor.getValue();
        assertNotNull(savedUser.getPasswordHash());
        assertNotEquals(password, savedUser.getPasswordHash(), "Password must be hashed");
    }

    @Test
    void register_existingVerified_throwsEmailInUse() {
        // arrange
        String email = "existing@example.com";
        TalentUser existing = new TalentUser(email, "hash");
        existing.setStatus(UserStatus.VERIFIED);
        when(userRepo.findByEmail(email)).thenReturn(Optional.of(existing));

        TalentRegistrationRequest req = new TalentRegistrationRequest(email, "pw");

        // act & assert
        assertThrows(EmailInUseException.class, () -> registrationService.register(req));

        // ensure we did not create a new token or save a new user
        verify(tokenRepo, never()).save(any());

    }

    @Test
    void register_existingPending_resendsToken() {
        // arrange
        String email = "pending@example.com";
        TalentUser existing = new TalentUser(email, "someHash");
        existing.setStatus(UserStatus.PENDING);
        when(userRepo.findByEmail(email)).thenReturn(Optional.of(existing));

        ArgumentCaptor<VerificationToken> tokenCaptor = ArgumentCaptor.forClass(VerificationToken.class);

        TalentRegistrationRequest req = new TalentRegistrationRequest(email, "pw");

        // act
        TalentRegistrationResponse resp = registrationService.register(req);

        // assert
        verify(tokenRepo, times(1)).save(tokenCaptor.capture());
        VerificationToken savedToken = tokenCaptor.getValue();
        assertNotNull(savedToken.getToken(), "Resent token should be created");
        assertEquals(existing, savedToken.getUser(), "Token should point to existing user");

        assertNotNull(resp);
        assertEquals(savedToken.getToken(), resp.getToken(), "Response token should equal saved token");
        assertEquals("VERIFICATION_RESENT", resp.getMessage(), "Response message should indicate resend");
    }

}