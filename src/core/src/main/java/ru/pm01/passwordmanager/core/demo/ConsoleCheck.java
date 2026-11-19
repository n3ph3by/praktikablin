package ru.pm01.passwordmanager.core.demo;

import java.nio.charset.StandardCharsets;
import java.util.List;

import ru.pm01.passwordmanager.core.crypto.AesGcmCryptoService;
import ru.pm01.passwordmanager.core.crypto.PasswordMasker;
import ru.pm01.passwordmanager.core.crypto.WrongMasterPasswordException;
import ru.pm01.passwordmanager.core.generator.GeneratorOptions;
import ru.pm01.passwordmanager.core.generator.PasswordGenerator;
import ru.pm01.passwordmanager.core.generator.StrengthEvaluator;
import ru.pm01.passwordmanager.core.model.Category;
import ru.pm01.passwordmanager.core.model.PasswordEntry;
import ru.pm01.passwordmanager.core.model.ValidationException;
import ru.pm01.passwordmanager.core.storage.InMemoryVaultStorage;
import ru.pm01.passwordmanager.core.vault.PasswordVault;
import ru.pm01.passwordmanager.core.vault.VaultLockedException;

/**
 * Ручная проверка ядра без интерфейса (день 3): запуск из консоли командой
 * {@code gradlew :core:manualCheck}. Последовательно выполняет основные сценарии ТЗ
 * и печатает результат каждого шага.
 */
public final class ConsoleCheck {

    private static int passed;
    private static int failed;

    private ConsoleCheck() {
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Ручная проверка ядра «Менеджер паролей»");
        System.out.println("========================================");

        InMemoryVaultStorage storage = new InMemoryVaultStorage();
        PasswordVault vault = new PasswordVault(storage, new AesGcmCryptoService());
        char[] master = "Practice2026".toCharArray();

        // 1. Создание хранилища
        vault.create(master.clone());
        check(1, "Создание хранилища с мастер-паролем из 12 символов",
                vault.isUnlocked() && vault.size() == 0, "открыто, записей: " + vault.size());

        // 2. Короткий мастер-пароль
        try {
            new PasswordVault(new InMemoryVaultStorage(), new AesGcmCryptoService()).create("1234567".toCharArray());
            check(2, "Отказ при мастер-пароле из 7 символов", false, "пароль принят");
        } catch (IllegalArgumentException e) {
            check(2, "Отказ при мастер-пароле из 7 символов", true, e.getMessage());
        }

        // 3. Добавление записей
        PasswordEntry gmail = vault.add(PasswordEntry.newEntry("Gmail", "ivan.petrov@gmail.com", "Qw!8nT4@pL2s",
                "https://mail.google.com", "", Category.EMAIL));
        vault.add(PasswordEntry.newEntry("Сбербанк Онлайн", "ivan.petrov", "Kx7#mQ2!vR9z",
                "https://online.sberbank.ru", "Вход по логину", Category.FINANCE));
        PasswordEntry steam = vault.add(PasswordEntry.newEntry("Steam", "ivan_gamer", "St3am!Play",
                "https://store.steampowered.com", "", Category.GAMES));
        check(3, "Добавление трёх записей", vault.size() == 3, "записей: " + vault.size());

        // 4. Проверка обязательных полей
        try {
            vault.add(PasswordEntry.newEntry("   ", "user", "", "", "", Category.OTHER));
            check(4, "Отказ при пустом названии и пароле", false, "запись сохранена");
        } catch (ValidationException e) {
            check(4, "Отказ при пустом названии и пароле", e.getErrors().size() == 2, String.join("; ", e.getErrors()));
        }

        // 5. Сортировка списка
        check(5, "Список отсортирован по названию", titles(vault.getAll()).equals("Gmail, Steam, Сбербанк Онлайн"),
                titles(vault.getAll()));

        // 6. Поиск
        List<PasswordEntry> found = vault.search("GMAIL", null);
        check(6, "Поиск «GMAIL» без учёта регистра", found.size() == 1, titles(found));
        found = vault.search("сбер", null);
        check(7, "Поиск «сбер» по кириллице", found.size() == 1, titles(found));
        found = vault.search("Kx7#mQ2", null);
        check(8, "Поиск по паролю ничего не находит (защита)", found.isEmpty(), "найдено: " + found.size());

        // 7. Фильтр по категории
        found = vault.search(null, Category.FINANCE);
        check(9, "Фильтр по категории «Финансы»", found.size() == 1, titles(found));

        // 8. Редактирование
        steam.setLogin("new_gamer");
        PasswordEntry updated = vault.update(steam);
        check(10, "Изменение логина записи Steam", "new_gamer".equals(vault.get(steam.getId()).getLogin()),
                "логин: " + updated.getLogin());

        // 9. Удаление
        boolean deleted = vault.delete(steam.getId());
        check(11, "Удаление записи Steam", deleted && vault.size() == 2, "записей: " + vault.size());

        // 10. Блокировка
        vault.lock();
        try {
            vault.getAll();
            check(12, "После блокировки доступ к записям запрещён", false, "данные доступны");
        } catch (VaultLockedException e) {
            check(12, "После блокировки доступ к записям запрещён", true, e.getMessage());
        }

        // 11. «Перезапуск» программы: новый объект на тех же сохранённых данных
        PasswordVault reopened = new PasswordVault(storage, new AesGcmCryptoService());
        try {
            reopened.unlock("WrongPass1".toCharArray());
            check(13, "Неверный мастер-пароль отклоняется", false, "хранилище открыто");
        } catch (WrongMasterPasswordException e) {
            check(13, "Неверный мастер-пароль отклоняется", true, e.getMessage());
        }
        reopened.unlock(master.clone());
        check(14, "После «перезапуска» данные восстановлены", reopened.size() == 2,
                "записей: " + reopened.size() + " (" + titles(reopened.getAll()) + ")");

        // 12. Шифрование данных
        String raw = new String(storage.getRawData(), StandardCharsets.ISO_8859_1);
        check(15, "В сохранённых данных нет открытых паролей и логинов",
                !raw.contains("Qw!8nT4@pL2s") && !raw.contains("ivan.petrov") && raw.startsWith("PMV1"),
                "размер контейнера " + raw.length() + " байт, сигнатура " + raw.substring(0, 4));

        // 13. Генератор и оценка надёжности
        PasswordGenerator generator = new PasswordGenerator();
        StrengthEvaluator evaluator = new StrengthEvaluator();
        String p16 = generator.generate(GeneratorOptions.defaults());
        check(16, "Генерация пароля длиной 16", p16.length() == 16,
                p16 + " - " + evaluator.evaluate(p16).getDisplayName());
        String p4 = generator.generate(GeneratorOptions.defaults().length(4));
        check(17, "Пароль длиной 4 содержит все 4 набора символов", p4.matches("(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{4}"), p4);
        check(18, "Оценка надёжности: qwerty / helloworld / Tr0ub4dor&3",
                evaluator.evaluate("qwerty").getScore() == 0
                        && evaluator.evaluate("helloworld").getScore() == 2
                        && evaluator.evaluate("Tr0ub4dor&3").getScore() == 3,
                evaluator.evaluate("qwerty").getDisplayName() + " / " + evaluator.evaluate("helloworld").getDisplayName()
                        + " / " + evaluator.evaluate("Tr0ub4dor&3").getDisplayName());

        // 14. Маскирование
        String masked = PasswordMasker.mask(gmail.getPassword());
        check(19, "Маскирование пароля", "••••••••".equals(masked), masked);

        System.out.println("========================================");
        System.out.println("Итого проверок: " + (passed + failed) + ", успешно: " + passed + ", с ошибкой: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void check(int no, String title, boolean ok, String details) {
        if (ok) passed++; else failed++;
        System.out.printf("[%s] %2d. %s: %s%n", ok ? "ОК" : "ОШИБКА", no, title, details);
    }

    private static String titles(List<PasswordEntry> list) {
        StringBuilder sb = new StringBuilder();
        for (PasswordEntry e : list) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(e.getTitle());
        }
        return sb.toString();
    }
}
