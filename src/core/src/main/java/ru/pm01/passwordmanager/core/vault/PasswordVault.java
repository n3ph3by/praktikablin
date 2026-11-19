package ru.pm01.passwordmanager.core.vault;

import java.io.IOException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.LongSupplier;

import javax.crypto.SecretKey;

import ru.pm01.passwordmanager.core.crypto.CryptoService;
import ru.pm01.passwordmanager.core.crypto.KeyParams;
import ru.pm01.passwordmanager.core.crypto.WrongMasterPasswordException;
import ru.pm01.passwordmanager.core.model.Category;
import ru.pm01.passwordmanager.core.model.EntryValidator;
import ru.pm01.passwordmanager.core.model.PasswordEntry;
import ru.pm01.passwordmanager.core.storage.VaultSerializer;
import ru.pm01.passwordmanager.core.storage.VaultStorage;

/**
 * Хранилище паролей - главный класс бизнес-логики (паттерн «Фасад»).
 * <p>
 * Жизненный цикл: {@link #create} (первый запуск) или {@link #unlock} → работа с записями →
 * {@link #lock}. Пока хранилище заблокировано, ключа и расшифрованных данных в памяти нет.
 * <p>
 * Каждое изменение сразу шифруется и сохраняется. Если запись на диск не удалась,
 * изменение в памяти откатывается, чтобы список на экране не расходился с файлом.
 * <p>
 * Методы синхронизированы: интерфейс вызывает их из фонового потока.
 */
public final class PasswordVault {

    public static final int MIN_MASTER_LENGTH = 8;

    private final VaultStorage storage;
    private final CryptoService crypto;
    private final LongSupplier clock;
    private final VaultSerializer serializer = new VaultSerializer();
    private final EntryValidator validator = new EntryValidator();
    private final Map<String, PasswordEntry> entries = new LinkedHashMap<>();

    private SecretKey key;
    private KeyParams keyParams;

    public PasswordVault(VaultStorage storage, CryptoService crypto) {
        this(storage, crypto, System::currentTimeMillis);
    }

    /** @param clock источник времени (в тестах подставляются фиксированные значения) */
    public PasswordVault(VaultStorage storage, CryptoService crypto, LongSupplier clock) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.crypto = Objects.requireNonNull(crypto, "crypto");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    // ------------------------------------------------------------ жизненный цикл

    public synchronized boolean isCreated() {
        return storage.exists();
    }

    public synchronized boolean isUnlocked() {
        return key != null;
    }

    /** Создаёт новое пустое хранилище, защищённое мастер-паролем. */
    public synchronized void create(char[] masterPassword) throws IOException {
        if (storage.exists()) {
            throw new IllegalStateException("Хранилище уже создано");
        }
        checkMasterPassword(masterPassword);
        KeyParams params = crypto.newKeyParams();
        SecretKey newKey = crypto.deriveKey(masterPassword, params);
        entries.clear();
        writeAll(entries.values(), newKey, params);
        key = newKey;
        keyParams = params;
    }

    /** Расшифровывает хранилище мастер-паролем. */
    public synchronized void unlock(char[] masterPassword) throws IOException, WrongMasterPasswordException {
        if (!storage.exists()) {
            throw new IllegalStateException("Хранилище ещё не создано");
        }
        byte[] data = storage.read();
        KeyParams params = crypto.readKeyParams(data);
        SecretKey candidate = crypto.deriveKey(masterPassword, params);
        byte[] plain = crypto.decrypt(data, candidate);
        try {
            List<PasswordEntry> loaded = serializer.deserialize(plain);
            entries.clear();
            for (PasswordEntry e : loaded) {
                entries.put(e.getId(), e);
            }
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
        key = candidate;
        keyParams = params;
    }

    /** Блокирует хранилище: ключ и расшифрованные записи удаляются из памяти. */
    public synchronized void lock() {
        key = null;
        keyParams = null;
        entries.clear();
    }

    /** Полностью удаляет хранилище (если пользователь забыл мастер-пароль). */
    public synchronized void reset() throws IOException {
        lock();
        storage.delete();
    }

    public synchronized void changeMasterPassword(char[] currentPassword, char[] newPassword)
            throws IOException, WrongMasterPasswordException {
        requireUnlocked();
        SecretKey check = crypto.deriveKey(currentPassword, keyParams);
        if (!MessageDigest.isEqual(check.getEncoded(), key.getEncoded())) {
            throw new WrongMasterPasswordException();
        }
        checkMasterPassword(newPassword);
        KeyParams params = crypto.newKeyParams();          // новая соль
        SecretKey newKey = crypto.deriveKey(newPassword, params);
        writeAll(entries.values(), newKey, params);
        key = newKey;
        keyParams = params;
    }

    // ------------------------------------------------------------ операции с записями

    public synchronized PasswordEntry add(PasswordEntry entry) throws IOException {
        requireUnlocked();
        PasswordEntry e = normalize(entry.copy());
        validator.check(e);
        if (entries.containsKey(e.getId())) {
            throw new IllegalArgumentException("Запись с таким идентификатором уже существует");
        }
        long now = clock.getAsLong();
        e.setCreatedAt(now);
        e.setUpdatedAt(now);
        entries.put(e.getId(), e);
        try {
            save();
        } catch (IOException ex) {
            entries.remove(e.getId());                      // откат
            throw ex;
        }
        return e.copy();
    }

    public synchronized PasswordEntry update(PasswordEntry entry) throws IOException {
        requireUnlocked();
        PasswordEntry old = entries.get(entry.getId());
        if (old == null) {
            throw new NoSuchElementException("Запись не найдена: " + entry.getId());
        }
        PasswordEntry e = normalize(entry.copy());
        validator.check(e);
        e.setCreatedAt(old.getCreatedAt());
        e.setUpdatedAt(clock.getAsLong());
        entries.put(e.getId(), e);
        try {
            save();
        } catch (IOException ex) {
            entries.put(old.getId(), old);                  // откат
            throw ex;
        }
        return e.copy();
    }

    public synchronized boolean delete(String id) throws IOException {
        requireUnlocked();
        PasswordEntry old = entries.remove(id);
        if (old == null) {
            return false;
        }
        try {
            save();
        } catch (IOException ex) {
            entries.put(id, old);                           // откат
            throw ex;
        }
        return true;
    }

    /** Запись по идентификатору (копия) или null. */
    public synchronized PasswordEntry get(String id) {
        requireUnlocked();
        PasswordEntry e = entries.get(id);
        return e == null ? null : e.copy();
    }

    public synchronized List<PasswordEntry> getAll() {
        return search(null, null);
    }

    public synchronized List<PasswordEntry> search(String query, Category category) {
        requireUnlocked();
        List<PasswordEntry> found = EntrySearch.filter(entries.values(), query, category);
        List<PasswordEntry> copies = new ArrayList<>(found.size());
        for (PasswordEntry e : found) {
            copies.add(e.copy());
        }
        return copies;
    }

    public synchronized int size() {
        requireUnlocked();
        return entries.size();
    }

    // ------------------------------------------------------------ служебные методы

    private void save() throws IOException {
        writeAll(entries.values(), key, keyParams);
    }

    private void writeAll(Collection<PasswordEntry> list, SecretKey k, KeyParams p) throws IOException {
        byte[] plain = serializer.serialize(list);
        try {
            storage.write(crypto.encrypt(plain, k, p));
        } finally {
            Arrays.fill(plain, (byte) 0);                   // открытые данные не храним дольше нужного
        }
    }

    private void requireUnlocked() {
        if (key == null) {
            throw new VaultLockedException();
        }
    }

    static void checkMasterPassword(char[] password) {
        if (password == null || password.length < MIN_MASTER_LENGTH) {
            throw new IllegalArgumentException("Мастер-пароль должен содержать не менее "
                    + MIN_MASTER_LENGTH + " символов");
        }
        for (char c : password) {
            if (!Character.isWhitespace(c)) {
                return;
            }
        }
        throw new IllegalArgumentException("Мастер-пароль не может состоять только из пробелов");
    }

    /** Убирает пробелы по краям в названии, логине и адресе. Пароль не трогаем - пробел может быть его частью. */
    private static PasswordEntry normalize(PasswordEntry e) {
        e.setTitle(e.getTitle().trim());
        e.setLogin(e.getLogin().trim());
        e.setUrl(e.getUrl().trim());
        return e;
    }
}
