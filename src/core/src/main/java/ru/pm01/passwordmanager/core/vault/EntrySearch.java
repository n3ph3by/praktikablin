package ru.pm01.passwordmanager.core.vault;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import ru.pm01.passwordmanager.core.model.Category;
import ru.pm01.passwordmanager.core.model.PasswordEntry;

/**
 * Поиск и фильтрация записей.
 * <ul>
 *     <li>регистр не учитывается (в том числе для кириллицы), «ё» приравнивается к «е»;</li>
 *     <li>запрос из нескольких слов - запись должна содержать все слова;</li>
 *     <li>поиск идёт по названию, логину, адресу, заметке и категории,
 *     но <b>не по паролю</b> - иначе по результатам поиска можно было бы подбирать пароль.</li>
 * </ul>
 */
public final class EntrySearch {

    private static final Locale RU = Locale.forLanguageTag("ru");

    /** Сортировка по названию без учёта регистра. */
    public static final Comparator<PasswordEntry> BY_TITLE =
            Comparator.comparing((PasswordEntry e) -> normalize(e.getTitle()))
                    .thenComparing(PasswordEntry::getId);

    private EntrySearch() {
    }

    /**
     * @param query    строка поиска; null или пустая - без фильтра по тексту
     * @param category категория; null - все категории
     */
    public static List<PasswordEntry> filter(Collection<PasswordEntry> entries, String query, Category category) {
        String[] terms = splitTerms(query);
        List<PasswordEntry> result = new ArrayList<>();
        for (PasswordEntry e : entries) {
            if (category != null && e.getCategory() != category) {
                continue;
            }
            if (matches(e, terms)) {
                result.add(e);
            }
        }
        result.sort(BY_TITLE);
        return result;
    }

    static String normalize(String s) {
        if (s == null) {
            return "";
        }
        return s.toLowerCase(RU).replace('ё', 'е').trim();
    }

    private static String[] splitTerms(String query) {
        String q = normalize(query);
        return q.isEmpty() ? new String[0] : q.split("\\s+");
    }

    private static boolean matches(PasswordEntry e, String[] terms) {
        if (terms.length == 0) {
            return true;
        }
        String haystack = normalize(e.getTitle() + '\n' + e.getLogin() + '\n' + e.getUrl()
                + '\n' + e.getNote() + '\n' + e.getCategory().getDisplayName());
        for (String term : terms) {
            if (!haystack.contains(term)) {
                return false;
            }
        }
        return true;
    }
}
