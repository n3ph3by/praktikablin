package ru.pm01.passwordmanager.core.generator;

/**
 * Параметры генератора паролей (длина и используемые наборы символов).
 * Сеттеры возвращают {@code this}, что позволяет записывать настройки цепочкой:
 * {@code GeneratorOptions.defaults().length(20).symbols(false)}.
 */
public final class GeneratorOptions {

    public static final int MIN_LENGTH = 4;
    public static final int MAX_LENGTH = 64;
    public static final int DEFAULT_LENGTH = 16;

    private int length = DEFAULT_LENGTH;
    private boolean upper = true;
    private boolean lower = true;
    private boolean digits = true;
    private boolean symbols = true;
    private boolean excludeAmbiguous = false;

    public static GeneratorOptions defaults() {
        return new GeneratorOptions();
    }

    public GeneratorOptions length(int length) { this.length = length; return this; }
    public GeneratorOptions upper(boolean upper) { this.upper = upper; return this; }
    public GeneratorOptions lower(boolean lower) { this.lower = lower; return this; }
    public GeneratorOptions digits(boolean digits) { this.digits = digits; return this; }
    public GeneratorOptions symbols(boolean symbols) { this.symbols = symbols; return this; }
    /** Исключить похожие символы (I, l, 1, O, 0, o, |), которые легко перепутать. */
    public GeneratorOptions excludeAmbiguous(boolean exclude) { this.excludeAmbiguous = exclude; return this; }

    public int getLength() { return length; }
    public boolean isUpper() { return upper; }
    public boolean isLower() { return lower; }
    public boolean isDigits() { return digits; }
    public boolean isSymbols() { return symbols; }
    public boolean isExcludeAmbiguous() { return excludeAmbiguous; }

    /** Количество выбранных наборов символов. */
    public int enabledGroupCount() {
        int n = 0;
        if (upper) n++;
        if (lower) n++;
        if (digits) n++;
        if (symbols) n++;
        return n;
    }
}
