package com.Semicolon.services.auth;

import com.Semicolon.data.models.TalentProfile;
import com.Semicolon.data.models.TalentUser;
import com.Semicolon.data.models.UserStatus;
import com.Semicolon.data.repositories.TalentProfileRepository;
import com.Semicolon.data.repositories.TalentUserRepository;
import com.Semicolon.dto.request.TalentProfileRequest;
import com.Semicolon.dto.response.TalentProfileResponse;
import com.Semicolon.exceptions.api.UserNotFoundException;
import com.Semicolon.services.profile.TalentProfileServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TalentProfileServiceImplTest {

    @Mock
    private TalentProfileRepository profileRepo;

    @Mock
    private TalentUserRepository userRepo;

    private TalentProfileServiceImpl svc;

    @BeforeEach
    void setUp() {
        svc = new TalentProfileServiceImpl(profileRepo, userRepo);
    }

    @Test
    void viewProfile_whenProfileExists_returnsMappedResponse() {
        UUID userId = UUID.randomUUID();

        TalentUser user = new TalentUser();
        user.setId(userId);
        user.setEmail("u@example.com");
        user.setPasswordHash("hash");
        user.setStatus(UserStatus.VERIFIED);

        TalentProfile p = new TalentProfile();
        p.setId(UUID.randomUUID());
        p.setUser(user);
        p.setStatementOfPurpose("My SOP");
        p.setTranscript("transcript.pdf");
        p.setCreatedAt(Instant.now());
        p.setUpdatedAt(Instant.now());

        when(profileRepo.findByUserId(userId)).thenReturn(Optional.of(p));

        TalentProfileResponse resp = svc.viewProfile(userId);

        assertNotNull(resp);
        assertEquals(p.getId(), resp.getId());
        assertEquals(userId, resp.getUserId());
        assertEquals("My SOP", resp.getStatementOfPurpose());
        assertEquals("transcript.pdf", resp.getTranscript());
        assertEquals(100, resp.getCompleteness());            // both fields present -> 100
        assertTrue(resp.getMissing().isEmpty());
        assertNotNull(resp.getCreatedAt());
        assertNotNull(resp.getUpdatedAt());

        verify(profileRepo, times(1)).findByUserId(userId);
    }

    @Test
    void viewProfile_whenNoProfile_returnsFriendlyEmptyResponse() {
        UUID userId = UUID.randomUUID();

        when(profileRepo.findByUserId(userId)).thenReturn(Optional.empty());

        TalentProfileResponse resp = svc.viewProfile(userId);

        assertNotNull(resp);
        assertNull(resp.getId());
        assertEquals(userId, resp.getUserId());
        assertNull(resp.getStatementOfPurpose());
        assertNull(resp.getTranscript());
        assertEquals(0, resp.getCompleteness());
        assertEquals(List.of("statementOfPurpose", "transcript"), resp.getMissing());
        assertNull(resp.getCreatedAt());
        assertNull(resp.getUpdatedAt());

        verify(profileRepo, times(1)).findByUserId(userId);
    }

    @Test
    void updateProfile_createNewProfile_whenNoneExists() {
        UUID userId = UUID.randomUUID();

        TalentUser user = new TalentUser();
        user.setId(userId);
        user.setEmail("new@example.com");
        user.setPasswordHash("hash");
        user.setStatus(UserStatus.VERIFIED);

        when(userRepo.findById(userId)).thenReturn(Optional.of(user));
        when(profileRepo.findByUser(user)).thenReturn(Optional.empty());

        // Make save return the same profile but with an id set (simulate JPA)
        when(profileRepo.save(any(TalentProfile.class))).thenAnswer(invocation -> {
            TalentProfile arg = invocation.getArgument(0);
            if (arg.getId() == null) arg.setId(UUID.randomUUID());
            return arg;
        });

        TalentProfileRequest req = new TalentProfileRequest("My SOP", "doc.pdf");

        TalentProfileResponse resp = svc.updateProfile(userId, req);

        assertNotNull(resp);
        assertEquals(userId, resp.getUserId());
        assertEquals("My SOP", resp.getStatementOfPurpose());
        assertEquals("doc.pdf", resp.getTranscript());
        assertEquals(100, resp.getCompleteness());
        assertTrue(resp.getMissing().isEmpty());
        assertNotNull(resp.getId());

        // capture saved
        ArgumentCaptor<TalentProfile> cap = ArgumentCaptor.forClass(TalentProfile.class);
        verify(profileRepo, times(1)).save(cap.capture());
        TalentProfile saved = cap.getValue();
        assertEquals("My SOP", saved.getStatementOfPurpose());
        assertEquals("doc.pdf", saved.getTranscript());
        assertEquals(user, saved.getUser());
    }

    @Test
    void updateProfile_updateExisting_updatesFields() {
        UUID userId = UUID.randomUUID();

        TalentUser user = new TalentUser();
        user.setId(userId);
        user.setEmail("u2@example.com");
        user.setPasswordHash("hash");
        user.setStatus(UserStatus.VERIFIED);

        TalentProfile existing = new TalentProfile();
        existing.setId(UUID.randomUUID());
        existing.setUser(user);
        existing.setStatementOfPurpose("Old SOP");
        existing.setTranscript(null); // missing

        when(userRepo.findById(userId)).thenReturn(Optional.of(user));
        when(profileRepo.findByUser(user)).thenReturn(Optional.of(existing));
        when(profileRepo.save(any(TalentProfile.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // update only transcript, leave SOP unchanged
        TalentProfileRequest req = new TalentProfileRequest(null, "uploaded.pdf");

        TalentProfileResponse resp = svc.updateProfile(userId, req);

        assertNotNull(resp);
        assertEquals(userId, resp.getUserId());
        assertEquals("Old SOP", resp.getStatementOfPurpose());      // unchanged
        assertEquals("uploaded.pdf", resp.getTranscript());         // updated
        assertEquals(100, resp.getCompleteness());                  // now both present -> 100
        assertTrue(resp.getMissing().isEmpty());

        // verify save got called with updated profile
        ArgumentCaptor<TalentProfile> cap = ArgumentCaptor.forClass(TalentProfile.class);
        verify(profileRepo, times(1)).save(cap.capture());
        TalentProfile saved = cap.getValue();
        assertEquals("Old SOP", saved.getStatementOfPurpose());
        assertEquals("uploaded.pdf", saved.getTranscript());
    }

    @Test
    void updateProfile_userNotFound_throwsUserNotFoundException() {
        UUID userId = UUID.randomUUID();
        when(userRepo.findById(userId)).thenReturn(Optional.empty());

        TalentProfileRequest req = new TalentProfileRequest("x", "y");

        assertThrows(UserNotFoundException.class, () -> svc.updateProfile(userId, req));

        verify(profileRepo, never()).save(any());
    }
}
