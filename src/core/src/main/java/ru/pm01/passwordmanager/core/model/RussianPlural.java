package ru.pm01.passwordmanager.core.model;

/**
 * Склонение существительного после числительного по правилам русского языка.
 * <p>
 * Не зависит от языка системы: стандартный механизм Android (plurals) выбирает форму
 * по правилам системной локали, и на телефоне с английским языком получалось «7 записи»
 * (исправление BUG-001).
 */
public final class RussianPlural {

    private RussianPlural() {
    }

    /**
     * @param one  форма для 1, 21, 101… («запись»)
     * @param few  форма для 2-4, 22-24… («записи»)
     * @param many форма для 0, 5-20, 25-30… («записей»)
     */
    public static String select(long n, String one, String few, String many) {
        long abs = Math.abs(n);
        long mod10 = abs % 10;
        long mod100 = abs % 100;
        if (mod10 == 1 && mod100 != 11) {
            return one;
        }
        if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) {
            return few;
        }
        return many;
    }

    /** «7 записей», «1 запись», «22 записи». */
    public static String entries(long n) {
        return n + " " + select(n, "запись", "записи", "записей");
    }
}
