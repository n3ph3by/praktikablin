package ru.pm01.passwordmanager.core.model;

/**
 * Категория учётной записи. Используется для фильтрации списка.
 */
public enum Category {
    GENERAL("Общее"),
    SOCIAL("Соцсети"),
    EMAIL("Почта"),
    FINANCE("Финансы"),
    WORK("Работа"),
    SHOPPING("Покупки"),
    GAMES("Игры"),
    OTHER("Другое");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    /** Название категории для отображения в интерфейсе. */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Безопасное восстановление категории по имени из файла.
     * Неизвестное имя (например, из более новой версии программы) не ломает загрузку.
     */
    public static Category fromName(String name) {
        if (name == null || name.isEmpty()) {
            return GENERAL;
        }
        for (Category c : values()) {
            if (c.name().equals(name)) {
                return c;
            }
        }
        return OTHER;
    }
}
