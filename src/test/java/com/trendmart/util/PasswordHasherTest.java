package com.trendmart.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    @Test
    void correctPasswordVerifies() {
        String stored = PasswordHasher.hash("Sunny-day-42");
        assertTrue(PasswordHasher.verify("Sunny-day-42", stored));
    }

    @Test
    void wrongPasswordIsRejected() {
        String stored = PasswordHasher.hash("Sunny-day-42");
        assertFalse(PasswordHasher.verify("sunny-day-42", stored));
        assertFalse(PasswordHasher.verify("", stored));
    }

    @Test
    void samePasswordGivesDifferentHashesBecauseOfRandomSalt() {
        assertNotEquals(PasswordHasher.hash("same-password-1"), PasswordHasher.hash("same-password-1"));
    }

    @Test
    void storedValueNeverContainsThePlainPassword() {
        String stored = PasswordHasher.hash("Sunny-day-42");
        assertFalse(stored.contains("Sunny-day-42"));
        assertTrue(stored.startsWith("pbkdf2$"));
        assertEquals(4, stored.split("\\$").length);
    }

    @Test
    void malformedOrMissingInputIsRejectedInsteadOfCrashing() {
        assertFalse(PasswordHasher.verify("x", "not-a-hash"));
        assertFalse(PasswordHasher.verify("x", "pbkdf2$abc$!!$??"));
        assertFalse(PasswordHasher.verify(null, PasswordHasher.hash("x1234567")));
        assertFalse(PasswordHasher.verify("x", null));
    }
}
