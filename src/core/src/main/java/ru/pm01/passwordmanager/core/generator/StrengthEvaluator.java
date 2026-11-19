package ru.pm01.passwordmanager.core.generator;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Оценка надёжности пароля по энтропии.
 * <p>
 * Энтропия H = L · log2(N), где L - длина пароля, N - размер алфавита,
 * определяемый по типам встречающихся символов. Дополнительно отсеиваются
 * популярные пароли, последовательности («abcdef», «123456») и повтор одного символа.
 */
public final class StrengthEvaluator {

    private static final Set<String> COMMON_PASSWORDS = new HashSet<>(Arrays.asList(
            "password", "123456", "12345678", "123456789", "1234567890", "qwerty",
            "qwerty123", "qwertyuiop", "111111", "000000", "1q2w3e4r", "1q2w3e4r5t",
            "abc123", "admin", "iloveyou", "letmein", "welcome", "monkey", "dragon",
            "zaq12wsx", "passw0rd", "p@ssw0rd", "пароль", "йцукен"));

    private static final int POOL_LOWER = 26;
    private static final int POOL_UPPER = 26;
    private static final int POOL_DIGITS = 10;
    private static final int POOL_SYMBOLS = 33;
    /** Кириллица и прочие не-ASCII символы (33 строчные + 33 заглавные буквы). */
    private static final int POOL_OTHER = 66;

    /** Энтропия пароля в битах. */
    public double entropyBits(String password) {
        if (password == null || password.isEmpty()) {
            return 0;
        }
        boolean lower = false, upper = false, digit = false, symbol = false, other = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (c >= 'a' && c <= 'z') lower = true;
            else if (c >= 'A' && c <= 'Z') upper = true;
            else if (c >= '0' && c <= '9') digit = true;
            else if (c < 128) symbol = true;
            else other = true;
        }
        int pool = (lower ? POOL_LOWER : 0) + (upper ? POOL_UPPER : 0) + (digit ? POOL_DIGITS : 0)
                + (symbol ? POOL_SYMBOLS : 0) + (other ? POOL_OTHER : 0);
        int length = password.codePointCount(0, password.length());
        return length * (Math.log(pool) / Math.log(2));
    }

    public PasswordStrength evaluate(String password) {
        if (password == null || password.isEmpty()) {
            return PasswordStrength.VERY_WEAK;
        }
        String lower = password.toLowerCase(Locale.ROOT);
        if (COMMON_PASSWORDS.contains(lower) || isRepeatedChar(password) || isSequence(lower)) {
            return PasswordStrength.VERY_WEAK;
        }
        double bits = entropyBits(password);
        PasswordStrength result;
        if (bits < 28) result = PasswordStrength.VERY_WEAK;
        else if (bits < 36) result = PasswordStrength.WEAK;
        else if (bits < 60) result = PasswordStrength.MEDIUM;
        else if (bits < 80) result = PasswordStrength.STRONG;
        else result = PasswordStrength.VERY_STRONG;

        // Короткий пароль не может считаться надёжным, даже если в нём все типы символов.
        if (password.length() < 8 && result.getScore() > PasswordStrength.WEAK.getScore()) {
            result = PasswordStrength.WEAK;
        }
        return result;
    }

    private static boolean isRepeatedChar(String s) {
        for (int i = 1; i < s.length(); i++) {
            if (s.charAt(i) != s.charAt(0)) {
                return false;
            }
        }
        return true;
    }

    /** Монотонная последовательность с шагом ±1 длиной от 4 символов: «abcd», «4321». */
    private static boolean isSequence(String s) {
        if (s.length() < 4) {
            return false;
        }
        int step = s.charAt(1) - s.charAt(0);
        if (Math.abs(step) != 1) {
            return false;
        }
        for (int i = 2; i < s.length(); i++) {
            if (s.charAt(i) - s.charAt(i - 1) != step) {
                return false;
            }
        }
        return true;
    }
}
