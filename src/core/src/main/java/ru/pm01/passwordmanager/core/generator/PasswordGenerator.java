package ru.pm01.passwordmanager.core.generator;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Генератор случайных паролей.
 * <p>
 * По умолчанию использует криптографически стойкий {@link SecureRandom}.
 * Алгоритм:
 * <ol>
 *     <li>из каждого выбранного набора берётся минимум один символ -
 *     так пароль гарантированно содержит все требуемые типы символов;</li>
 *     <li>оставшиеся позиции заполняются символами из объединения наборов;</li>
 *     <li>массив перемешивается алгоритмом Фишера-Йетса, чтобы «обязательные»
 *     символы не стояли всегда в начале.</li>
 * </ol>
 */
public final class PasswordGenerator {

    public static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    public static final String LOWER = "abcdefghijklmnopqrstuvwxyz";
    public static final String DIGITS = "0123456789";
    public static final String SYMBOLS = "!@#$%^&*()-_=+[]{};:,.?/";
    /** Символы, которые легко перепутать при чтении. */
    public static final String AMBIGUOUS = "Il1O0o|";

    private final Random random;

    public PasswordGenerator() {
        this(new SecureRandom());
    }

    /** Конструктор для тестов: позволяет подставить генератор с фиксированным seed. */
    public PasswordGenerator(Random random) {
        this.random = Objects.requireNonNull(random, "random");
    }

    public String generate(GeneratorOptions options) {
        Objects.requireNonNull(options, "options");
        int length = options.getLength();
        if (length < GeneratorOptions.MIN_LENGTH || length > GeneratorOptions.MAX_LENGTH) {
            throw new IllegalArgumentException("Длина пароля должна быть от "
                    + GeneratorOptions.MIN_LENGTH + " до " + GeneratorOptions.MAX_LENGTH + " символов");
        }

        List<String> groups = new ArrayList<>();
        if (options.isUpper()) groups.add(filter(UPPER, options));
        if (options.isLower()) groups.add(filter(LOWER, options));
        if (options.isDigits()) groups.add(filter(DIGITS, options));
        if (options.isSymbols()) groups.add(filter(SYMBOLS, options));
        if (groups.isEmpty()) {
            throw new IllegalArgumentException("Выберите хотя бы один набор символов");
        }

        StringBuilder all = new StringBuilder();
        for (String g : groups) {
            all.append(g);
        }

        char[] result = new char[length];
        int i = 0;
        for (String g : groups) {           // по одному символу из каждого набора
            result[i++] = pick(g);
        }
        for (; i < length; i++) {           // остальные - из всех наборов
            result[i] = pick(all);
        }
        shuffle(result);

        String password = new String(result);
        Arrays.fill(result, '\0');          // не оставляем копию пароля в памяти
        return password;
    }

    private char pick(CharSequence alphabet) {
        return alphabet.charAt(random.nextInt(alphabet.length()));
    }

    /** Перемешивание Фишера-Йетса: каждая перестановка равновероятна. */
    private void shuffle(char[] a) {
        for (int i = a.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            char t = a[i];
            a[i] = a[j];
            a[j] = t;
        }
    }

    private static String filter(String group, GeneratorOptions options) {
        if (!options.isExcludeAmbiguous()) {
            return group;
        }
        StringBuilder sb = new StringBuilder(group.length());
        for (int i = 0; i < group.length(); i++) {
            char c = group.charAt(i);
            if (AMBIGUOUS.indexOf(c) < 0) {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
