package ru.pm01.passwordmanager.core.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ошибка проверки данных учётной записи. Содержит все найденные нарушения сразу,
 * чтобы интерфейс мог показать их пользователю одним сообщением.
 */
public class ValidationException extends IllegalArgumentException {

    private final List<String> errors;

    public ValidationException(List<String> errors) {
        super(String.join("; ", errors));
        this.errors = Collections.unmodifiableList(new ArrayList<>(errors));
    }

    public List<String> getErrors() {
        return errors;
    }
}
