package com.devbridge.metier.services;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    @Test
    void hashUsesSaltAndVerifiesOriginalPassword() {
        String password = "Strong#123";

        String firstHash = PasswordHasher.hash(password);
        String secondHash = PasswordHasher.hash(password);

        assertNotEquals(firstHash, secondHash);
        assertTrue(firstHash.startsWith("pbkdf2$120000$"));
        assertTrue(PasswordHasher.verify(password, firstHash));
        assertFalse(PasswordHasher.verify("Wrong#123", firstHash));
    }

    @Test
    void verifyRejectsMissingOrUnsupportedHashes() {
        assertFalse(PasswordHasher.verify("Strong#123", null));
        assertFalse(PasswordHasher.verify("Strong#123", ""));
        assertFalse(PasswordHasher.verify("Strong#123", "plain-text-password"));
        assertFalse(PasswordHasher.verify("Strong#123", "pbkdf2$bad-iterations$c2FsdA==$aGFzaA=="));
        assertFalse(PasswordHasher.verify("Strong#123", "pbkdf2$120000$bad-salt$aGFzaA=="));
    }
}
