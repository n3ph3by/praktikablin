package ru.pm01.passwordmanager.core.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Учётная запись в хранилище паролей.
 * <p>
 * Объект изменяемый, поэтому хранилище ({@code PasswordVault}) никогда не отдаёт
 * наружу свои внутренние экземпляры - только копии (инкапсуляция).
 */
public final class PasswordEntry {

    private final String id;
    private String title;
    private String login;
    private String password;
    private String url;
    private String note;
    private Category category;
    private long createdAt;
    private long updatedAt;

    public PasswordEntry(String id, String title, String login, String password,
                         String url, String note, Category category,
                         long createdAt, long updatedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.title = nullToEmpty(title);
        this.login = nullToEmpty(login);
        this.password = nullToEmpty(password);
        this.url = nullToEmpty(url);
        this.note = nullToEmpty(note);
        this.category = category == null ? Category.GENERAL : category;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /** Новая запись с уникальным идентификатором; время создания проставит хранилище. */
    public static PasswordEntry newEntry(String title, String login, String password,
                                         String url, String note, Category category) {
        return new PasswordEntry(UUID.randomUUID().toString(), title, login, password,
                url, note, category, 0L, 0L);
    }

    /** Полная (глубокая) копия записи. */
    public PasswordEntry copy() {
        return new PasswordEntry(id, title, login, password, url, note, category, createdAt, updatedAt);
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getLogin() { return login; }
    public String getPassword() { return password; }
    public String getUrl() { return url; }
    public String getNote() { return note; }
    public Category getCategory() { return category; }
    public long getCreatedAt() { return createdAt; }
    public long getUpdatedAt() { return updatedAt; }

    public void setTitle(String title) { this.title = nullToEmpty(title); }
    public void setLogin(String login) { this.login = nullToEmpty(login); }
    public void setPassword(String password) { this.password = nullToEmpty(password); }
    public void setUrl(String url) { this.url = nullToEmpty(url); }
    public void setNote(String note) { this.note = nullToEmpty(note); }
    public void setCategory(Category category) { this.category = category == null ? Category.GENERAL : category; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PasswordEntry)) return false;
        PasswordEntry that = (PasswordEntry) o;
        return createdAt == that.createdAt
                && updatedAt == that.updatedAt
                && id.equals(that.id)
                && title.equals(that.title)
                && login.equals(that.login)
                && password.equals(that.password)
                && url.equals(that.url)
                && note.equals(that.note)
                && category == that.category;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, login, password, url, note, category, createdAt, updatedAt);
    }

    /** Пароль намеренно не выводится, чтобы он не попал в журналы (логи). */
    @Override
    public String toString() {
        return "PasswordEntry{id='" + id + "', title='" + title + "', login='" + login
                + "', category=" + category + '}';
    }
}
