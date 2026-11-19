package ru.pm01.passwordmanager.core.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Проверка корректности учётной записи перед сохранением.
 */
public final class EntryValidator {

    public static final int MAX_TITLE = 100;
    public static final int MAX_LOGIN = 256;
    public static final int MAX_PASSWORD = 256;
    public static final int MAX_URL = 2048;
    public static final int MAX_NOTE = 2000;

    /** Возвращает список ошибок; пустой список означает, что запись корректна. */
    public List<String> validate(PasswordEntry e) {
        List<String> errors = new ArrayList<>();
        if (e.getTitle().trim().isEmpty()) {
            errors.add("Название не может быть пустым");
        } else if (e.getTitle().length() > MAX_TITLE) {
            errors.add("Название длиннее " + MAX_TITLE + " символов");
        }
        if (e.getPassword().isEmpty()) {
            errors.add("Пароль не может быть пустым");
        } else if (e.getPassword().length() > MAX_PASSWORD) {
            errors.add("Пароль длиннее " + MAX_PASSWORD + " символов");
        }
        if (e.getLogin().length() > MAX_LOGIN) {
            errors.add("Логин длиннее " + MAX_LOGIN + " символов");
        }
        if (e.getUrl().length() > MAX_URL) {
            errors.add("Адрес сайта длиннее " + MAX_URL + " символов");
        }
        if (e.getNote().length() > MAX_NOTE) {
            errors.add("Заметка длиннее " + MAX_NOTE + " символов");
        }
        return errors;
    }

    /** Бросает {@link ValidationException}, если запись некорректна. */
    public void check(PasswordEntry e) {
        List<String> errors = validate(e);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }
}
