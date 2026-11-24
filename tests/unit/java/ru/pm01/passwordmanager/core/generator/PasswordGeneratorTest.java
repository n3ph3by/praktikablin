package ru.pm01.passwordmanager.core.generator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.util.Random;

import org.junit.Test;

/** Тесты генератора паролей. */
public class PasswordGeneratorTest {

    private final PasswordGenerator generator = new PasswordGenerator();

    @Test
    public void generatesPasswordOfDefaultLength() {
        assertEquals(16, generator.generate(GeneratorOptions.defaults()).length());
    }

    @Test
    public void generatesBoundaryLengths() {
        assertEquals(4, generator.generate(GeneratorOptions.defaults().length(4)).length());
        assertEquals(64, generator.generate(GeneratorOptions.defaults().length(64)).length());
    }

    @Test(expected = IllegalArgumentException.class)
    public void lengthBelowMinimumIsRejected() {
        generator.generate(GeneratorOptions.defaults().length(3));
    }

    @Test(expected = IllegalArgumentException.class)
    public void lengthAboveMaximumIsRejected() {
        generator.generate(GeneratorOptions.defaults().length(65));
    }

    @Test(expected = IllegalArgumentException.class)
    public void noCharacterGroupsIsRejected() {
        generator.generate(GeneratorOptions.defaults()
                .upper(false).lower(false).digits(false).symbols(false));
    }

    /** Граничное значение: даже при длине 4 присутствуют все 4 типа символов. */
    @Test
    public void containsEveryEnabledGroupEvenAtMinimumLength() {
        for (int i = 0; i < 500; i++) {
            String p = generator.generate(GeneratorOptions.defaults().length(4));
            assertTrue(p, containsAny(p, PasswordGenerator.UPPER));
            assertTrue(p, containsAny(p, PasswordGenerator.LOWER));
            assertTrue(p, containsAny(p, PasswordGenerator.DIGITS));
            assertTrue(p, containsAny(p, PasswordGenerator.SYMBOLS));
        }
    }

    @Test
    public void onlyDigitsWhenOnlyDigitsSelected() {
        String p = generator.generate(GeneratorOptions.defaults()
                .length(32).upper(false).lower(false).symbols(false));
        assertTrue(p, p.matches("[0-9]{32}"));
    }

    @Test
    public void excludeAmbiguousRemovesLookAlikeCharacters() {
        GeneratorOptions o = GeneratorOptions.defaults().length(64).excludeAmbiguous(true);
        for (int i = 0; i < 200; i++) {
            String p = generator.generate(o);
            assertTrue(p, !containsAny(p, PasswordGenerator.AMBIGUOUS));
        }
    }

    @Test
    public void consecutivePasswordsDiffer() {
        assertNotEquals(generator.generate(GeneratorOptions.defaults()),
                generator.generate(GeneratorOptions.defaults()));
    }

    @Test
    public void sameSeedGivesSamePassword() {
        String a = new PasswordGenerator(new Random(42)).generate(GeneratorOptions.defaults());
        String b = new PasswordGenerator(new Random(42)).generate(GeneratorOptions.defaults());
        assertEquals(a, b);
    }

    @Test
    public void generatedPasswordIsVeryStrong() {
        StrengthEvaluator evaluator = new StrengthEvaluator();
        assertEquals(PasswordStrength.VERY_STRONG,
                evaluator.evaluate(generator.generate(GeneratorOptions.defaults())));
    }

    private static boolean containsAny(String s, String chars) {
        for (int i = 0; i < s.length(); i++) {
            if (chars.indexOf(s.charAt(i)) >= 0) {
                return true;
            }
        }
        return false;
    }
}
