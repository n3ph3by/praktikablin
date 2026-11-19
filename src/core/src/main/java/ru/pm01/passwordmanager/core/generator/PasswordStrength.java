package ru.pm01.passwordmanager.core.generator;

/**
 * Уровень надёжности пароля. {@link #getScore()} - число от 0 до 4
 * для индикатора (полоски) в интерфейсе.
 */
public enum PasswordStrength {
    VERY_WEAK("Очень слабый"),
    WEAK("Слабый"),
    MEDIUM("Средний"),
    STRONG("Надёжный"),
    VERY_STRONG("Очень надёжный");

    private final String displayName;

    PasswordStrength(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getScore() {
        return ordinal();
    }
}
