package ru.pm01.passwordmanager.core.generator;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Тесты оценки надёжности пароля. */
public class StrengthEvaluatorTest {

    private final StrengthEvaluator evaluator = new StrengthEvaluator();

    @Test
    public void emptyAndNullAreVeryWeak() {
        assertEquals(PasswordStrength.VERY_WEAK, evaluator.evaluate(""));
        assertEquals(PasswordStrength.VERY_WEAK, evaluator.evaluate(null));
    }

    @Test
    public void commonPasswordsAreVeryWeakRegardlessOfCase() {
        assertEquals(PasswordStrength.VERY_WEAK, evaluator.evaluate("qwerty"));
        assertEquals(PasswordStrength.VERY_WEAK, evaluator.evaluate("PassWord"));
        assertEquals(PasswordStrength.VERY_WEAK, evaluator.evaluate("пароль"));
    }

    @Test
    public void sequencesAreVeryWeak() {
        assertEquals(PasswordStrength.VERY_WEAK, evaluator.evaluate("abcdefghij"));
        assertEquals(PasswordStrength.VERY_WEAK, evaluator.evaluate("98765432"));
    }

    @Test
    public void repeatedCharacterIsVeryWeak() {
        assertEquals(PasswordStrength.VERY_WEAK, evaluator.evaluate("aaaaaaaaaaaaaaaa"));
    }

    /** Граничное значение: пароль короче 8 символов не может быть «Средним» и выше. */
    @Test
    public void shortPasswordIsAtMostWeak() {
        assertEquals(PasswordStrength.WEAK, evaluator.evaluate("Ab1!xY7"));
    }

    @Test
    public void lowercaseWordIsMedium() {
        assertEquals(PasswordStrength.MEDIUM, evaluator.evaluate("helloworld"));
    }

    @Test
    public void mixedElevenCharsIsStrong() {
        assertEquals(PasswordStrength.STRONG, evaluator.evaluate("Tr0ub4dor&3"));
    }

    @Test
    public void longMixedIsVeryStrong() {
        assertEquals(PasswordStrength.VERY_STRONG, evaluator.evaluate("k#9Lm!2qZ@7vX$4w"));
    }

    @Test
    public void entropyOfLowercaseLetters() {
        // 4 · log2(26) ≈ 18.80 бита
        assertEquals(18.80, evaluator.entropyBits("abcd"), 0.01);
    }

    @Test
    public void cyrillicExtendsAlphabet() {
        // 14 символов, алфавит 66 (кириллица) + 10 (цифры) + 33 (символы) = 109
        double expected = 14 * (Math.log(109) / Math.log(2));
        assertEquals(expected, evaluator.entropyBits("ПриветМир2026!"), 0.01);
        assertEquals(PasswordStrength.VERY_STRONG, evaluator.evaluate("ПриветМир2026!"));
    }
}
