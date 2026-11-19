package ru.pm01.passwordmanager.core.crypto;

/**
 * Маскирование паролей при отображении на экране.
 */
public final class PasswordMasker {

    public static final char MASK_CHAR = '•';   // «•»
    /** Маска всегда одной длины, чтобы по ней нельзя было узнать длину пароля. */
    public static final int MASK_LENGTH = 8;

    private PasswordMasker() {
    }

    public static String mask(String password) {
        if (password == null || password.isEmpty()) {
            return "";
        }
        char[] mask = new char[MASK_LENGTH];
        java.util.Arrays.fill(mask, MASK_CHAR);
        return new String(mask);
    }
}
