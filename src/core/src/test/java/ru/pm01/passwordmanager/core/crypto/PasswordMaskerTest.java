package ru.pm01.passwordmanager.core.crypto;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

/** Тесты маскирования. */
public class PasswordMaskerTest {

    @Test
    public void maskHasFixedLengthIndependentOfPassword() {
        assertEquals("••••••••", PasswordMasker.mask("1"));
        assertEquals("••••••••", PasswordMasker.mask("a-very-long-password-with-32-chr"));
    }

    @Test
    public void emptyPasswordGivesEmptyMask() {
        assertEquals("", PasswordMasker.mask(""));
    }

    @Test
    public void nullPasswordGivesEmptyMask() {
        assertEquals("", PasswordMasker.mask(null));
    }

    @Test
    public void maskDoesNotRevealCharacters() {
        String secret = "S3cr3t!";
        String masked = PasswordMasker.mask(secret);
        for (char c : secret.toCharArray()) {
            assertFalse(masked.indexOf(c) >= 0);
        }
    }
}
