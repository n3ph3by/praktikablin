package ru.pm01.passwordmanager.core.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

/** Тесты проверки данных записи, граничные значения. */
public class EntryValidatorTest {

    private final EntryValidator validator = new EntryValidator();

    private static PasswordEntry entry(String title, String password) {
        return PasswordEntry.newEntry(title, "user", password, "", "", Category.GENERAL);
    }

    private static String repeat(char c, int n) {
        char[] a = new char[n];
        Arrays.fill(a, c);
        return new String(a);
    }

    @Test
    public void validEntryHasNoErrors() {
        assertTrue(validator.validate(entry("Почта", "secret")).isEmpty());
    }

    @Test
    public void titleOfMaxLengthIsAccepted() {
        assertTrue(validator.validate(entry(repeat('a', EntryValidator.MAX_TITLE), "p")).isEmpty());
    }

    @Test
    public void titleLongerThanMaxIsRejected() {
        assertEquals(1, validator.validate(entry(repeat('a', EntryValidator.MAX_TITLE + 1), "p")).size());
    }

    @Test
    public void blankTitleIsRejected() {
        assertEquals(1, validator.validate(entry("   ", "p")).size());
    }

    @Test
    public void allErrorsAreReportedAtOnce() {
        PasswordEntry e = entry("", "");
        e.setNote(repeat('n', EntryValidator.MAX_NOTE + 1));
        List<String> errors = validator.validate(e);
        assertEquals(3, errors.size());
    }

    @Test(expected = ValidationException.class)
    public void checkThrowsOnInvalidEntry() {
        validator.check(entry("", "p"));
    }
}
