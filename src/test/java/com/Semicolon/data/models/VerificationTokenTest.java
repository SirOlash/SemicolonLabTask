package com.Semicolon.data.models;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class VerificationTokenTest {

    @Test
    void constructor_setsFields_and_defaults() {
        // arrange
        TalentUser user = new TalentUser("tester@example.com", "pwHash");
        Instant expires = Instant.now().plus(1, ChronoUnit.DAYS);
        String tokenStr = UUID.randomUUID().toString();

        // act
        VerificationToken vt = new VerificationToken(tokenStr, user, expires);

        // assert - constructor values
        assertEquals(tokenStr, vt.getToken());
        assertSame(user, vt.getUser());            // same instance
        assertEquals(expires, vt.getExpiresAt());

        // default fields
        assertFalse(vt.isUsed(), "used should default to false");
        assertNull(vt.getCreatedAt(), "createdAt should be null before persist");
    }

    @Test
    void onCreate_setsCreatedAt() {
        // arrange
        TalentUser user = new TalentUser("tester2@example.com", "pwHash");
        Instant expires = Instant.now().plus(2, ChronoUnit.DAYS);
        VerificationToken vt = new VerificationToken("tok-abc", user, expires);

        // precondition
        assertNull(vt.getCreatedAt());

        // act: simulate @PrePersist lifecycle callback
        vt.onCreate();

        // assert
        assertNotNull(vt.getCreatedAt(), "createdAt should be set by onCreate()");
        // createdAt should be reasonably recent (not in the far future)
        assertTrue(vt.getCreatedAt().isBefore(Instant.now().plusSeconds(2)),
                "createdAt must be now or slightly earlier");
    }
}
