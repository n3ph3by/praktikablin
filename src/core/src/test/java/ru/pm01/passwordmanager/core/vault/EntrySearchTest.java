package ru.pm01.passwordmanager.core.vault;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import ru.pm01.passwordmanager.core.model.Category;
import ru.pm01.passwordmanager.core.model.PasswordEntry;

/** Тесты поиска и фильтрации. */
public class EntrySearchTest {

    private final List<PasswordEntry> entries = Arrays.asList(
            new PasswordEntry("1", "Gmail", "ivan.petrov@gmail.com", "Qwe!2345", "https://mail.google.com", "", Category.EMAIL, 1, 1),
            new PasswordEntry("2", "Сбербанк Онлайн", "ivan", "Bank$Pass1", "https://online.sberbank.ru", "карта зарплатная", Category.FINANCE, 1, 1),
            new PasswordEntry("3", "ВКонтакте", "+79001234567", "Vk#Secret9", "https://vk.com", "", Category.SOCIAL, 1, 1),
            new PasswordEntry("4", "Ёлка - магазин", "buyer", "Shop!777x", "", "подарки", Category.SHOPPING, 1, 1),
            new PasswordEntry("5", "Рабочий GitLab", "i.petrov", "GitLab#2026", "https://gitlab.company.ru", "VPN обязателен", Category.WORK, 1, 1));

    private static List<String> titles(List<PasswordEntry> list) {
        List<String> t = new ArrayList<>();
        for (PasswordEntry e : list) t.add(e.getTitle());
        return t;
    }

    @Test
    public void emptyQueryReturnsAllSortedByTitle() {
        List<PasswordEntry> r = EntrySearch.filter(entries, "", null);
        assertEquals(Arrays.asList("Gmail", "ВКонтакте", "Ёлка - магазин", "Рабочий GitLab", "Сбербанк Онлайн"), titles(r));
    }

    @Test
    public void nullQueryReturnsAll() {
        assertEquals(5, EntrySearch.filter(entries, null, null).size());
    }

    @Test
    public void searchIgnoresLatinCase() {
        assertEquals(Arrays.asList("Gmail"), titles(EntrySearch.filter(entries, "GMAIL", null)));
    }

    /** Регистр не учитывается и для кириллицы. */
    @Test
    public void searchIgnoresCyrillicCase() {
        assertEquals(Arrays.asList("Сбербанк Онлайн"), titles(EntrySearch.filter(entries, "сБЕР", null)));
    }

    /** «ё» и «е» считаются одной буквой. */
    @Test
    public void yoEqualsYe() {
        assertEquals(Arrays.asList("Ёлка - магазин"), titles(EntrySearch.filter(entries, "елка", null)));
    }

    @Test
    public void searchesLoginUrlAndNote() {
        assertEquals(2, EntrySearch.filter(entries, "petrov", null).size());       // логин
        assertEquals(1, EntrySearch.filter(entries, "vk.com", null).size());       // адрес
        assertEquals(1, EntrySearch.filter(entries, "зарплатная", null).size());   // заметка
    }

    @Test
    public void allWordsMustMatch() {
        assertEquals(Arrays.asList("Рабочий GitLab"), titles(EntrySearch.filter(entries, "petrov gitlab", null)));
    }

    @Test
    public void passwordIsNotSearchable() {
        assertTrue(EntrySearch.filter(entries, "Bank$Pass1", null).isEmpty());
    }

    @Test
    public void categoryFilterCombinesWithQuery() {
        assertEquals(Arrays.asList("ВКонтакте"), titles(EntrySearch.filter(entries, null, Category.SOCIAL)));
        assertTrue(EntrySearch.filter(entries, "gmail", Category.SOCIAL).isEmpty());
    }

    @Test
    public void unknownQueryReturnsEmptyList() {
        assertTrue(EntrySearch.filter(entries, "несуществующий сервис", null).isEmpty());
    }
}
