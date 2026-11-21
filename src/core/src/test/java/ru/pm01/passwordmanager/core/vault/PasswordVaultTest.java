package ru.pm01.passwordmanager.core.vault;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.NoSuchElementException;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.Before;
import org.junit.Test;

import ru.pm01.passwordmanager.core.crypto.AesGcmCryptoService;
import ru.pm01.passwordmanager.core.crypto.WrongMasterPasswordException;
import ru.pm01.passwordmanager.core.model.Category;
import ru.pm01.passwordmanager.core.model.PasswordEntry;
import ru.pm01.passwordmanager.core.model.ValidationException;
import ru.pm01.passwordmanager.core.storage.InMemoryVaultStorage;

/** Тесты хранилища паролей - основной бизнес-логики (23 теста). */
public class PasswordVaultTest {

    private static final char[] MASTER = "Master#2026".toCharArray();

    private final AesGcmCryptoService crypto = new AesGcmCryptoService(1_000);
    private final AtomicLong time = new AtomicLong(1_000_000L);
    private InMemoryVaultStorage storage;
    private PasswordVault vault;

    @Before
    public void setUp() {
        storage = new InMemoryVaultStorage();
        vault = new PasswordVault(storage, crypto, time::get);
    }

    private PasswordEntry sample(String title) {
        return PasswordEntry.newEntry(title, "user@mail.ru", "S3cr3t!pass", "https://site.ru", "", Category.GENERAL);
    }

    // ---------------------------------------------------------------- создание и разблокировка

    @Test
    public void newVaultIsNotCreatedAndLocked() {
        assertFalse(vault.isCreated());
        assertFalse(vault.isUnlocked());
    }

    @Test
    public void createMakesVaultUnlockedAndEmpty() throws Exception {
        vault.create(MASTER);
        assertTrue(vault.isCreated());
        assertTrue(vault.isUnlocked());
        assertEquals(0, vault.size());
    }

    @Test(expected = IllegalArgumentException.class)
    public void masterPasswordShorterThan8IsRejected() throws Exception {
        vault.create("1234567".toCharArray());
    }

    @Test
    public void masterPasswordOfExactly8IsAccepted() throws Exception {
        vault.create("12345678".toCharArray());
        assertTrue(vault.isUnlocked());
    }

    @Test(expected = IllegalArgumentException.class)
    public void masterPasswordOfSpacesIsRejected() throws Exception {
        vault.create("          ".toCharArray());
    }

    @Test(expected = IllegalStateException.class)
    public void createTwiceIsRejected() throws Exception {
        vault.create(MASTER);
        vault.create(MASTER);
    }

    @Test(expected = WrongMasterPasswordException.class)
    public void unlockWithWrongPasswordFails() throws Exception {
        vault.create(MASTER);
        vault.lock();
        vault.unlock("Wrong#2026".toCharArray());
    }

    @Test
    public void dataSurvivesLockAndUnlockInNewInstance() throws Exception {
        vault.create(MASTER);
        vault.add(sample("Почта"));
        vault.add(sample("Банк"));
        vault.lock();

        PasswordVault reopened = new PasswordVault(storage, crypto, time::get);
        reopened.unlock(MASTER);
        assertEquals(2, reopened.size());
        assertEquals("Банк", reopened.getAll().get(0).getTitle());
    }

    @Test
    public void lockClearsDataAndForbidsAccess() throws Exception {
        vault.create(MASTER);
        vault.add(sample("Почта"));
        vault.lock();
        assertFalse(vault.isUnlocked());
        try {
            vault.getAll();
            fail("Ожидалось VaultLockedException");
        } catch (VaultLockedException expected) {
            // ok
        }
    }

    @Test
    public void storedDataIsEncrypted() throws Exception {
        vault.create(MASTER);
        vault.add(sample("Почта"));
        String raw = new String(storage.getRawData(), StandardCharsets.ISO_8859_1);
        assertFalse(raw.contains("S3cr3t!pass"));
        assertFalse(raw.contains("user@mail.ru"));
    }

    // ---------------------------------------------------------------- CRUD

    @Test
    public void addStoresEntryWithTimestamps() throws Exception {
        vault.create(MASTER);
        PasswordEntry added = vault.add(sample("Почта"));
        PasswordEntry loaded = vault.get(added.getId());
        assertNotNull(loaded);
        assertEquals("Почта", loaded.getTitle());
        assertEquals(1_000_000L, loaded.getCreatedAt());
        assertEquals(1_000_000L, loaded.getUpdatedAt());
    }

    /** Название из одних пробелов не должно сохраняться (граничный случай «пустого» ввода). */
    @Test(expected = ValidationException.class)
    public void blankTitleIsRejected() throws Exception {
        vault.create(MASTER);
        vault.add(sample("    "));
    }

    @Test(expected = ValidationException.class)
    public void emptyPasswordIsRejected() throws Exception {
        vault.create(MASTER);
        PasswordEntry e = sample("Почта");
        e.setPassword("");
        vault.add(e);
    }

    @Test
    public void titleIsTrimmedButPasswordIsNot() throws Exception {
        vault.create(MASTER);
        PasswordEntry e = sample("  Почта  ");
        e.setPassword("  pass with spaces  ");
        PasswordEntry added = vault.add(e);
        assertEquals("Почта", added.getTitle());
        assertEquals("  pass with spaces  ", added.getPassword());
    }

    @Test
    public void updateChangesFieldsAndKeepsCreationTime() throws Exception {
        vault.create(MASTER);
        PasswordEntry added = vault.add(sample("Почта"));
        time.set(2_000_000L);
        added.setPassword("N3w-Pa$$word");
        vault.update(added);
        PasswordEntry loaded = vault.get(added.getId());
        assertEquals("N3w-Pa$$word", loaded.getPassword());
        assertEquals(1_000_000L, loaded.getCreatedAt());
        assertEquals(2_000_000L, loaded.getUpdatedAt());
    }

    @Test(expected = NoSuchElementException.class)
    public void updateOfUnknownEntryFails() throws Exception {
        vault.create(MASTER);
        vault.update(sample("Нет такой"));
    }

    @Test
    public void deleteRemovesEntry() throws Exception {
        vault.create(MASTER);
        PasswordEntry added = vault.add(sample("Почта"));
        assertTrue(vault.delete(added.getId()));
        assertNull(vault.get(added.getId()));
        assertFalse(vault.delete(added.getId()));
    }

    @Test
    public void returnedEntriesAreCopies() throws Exception {
        vault.create(MASTER);
        PasswordEntry added = vault.add(sample("Почта"));
        vault.getAll().get(0).setPassword("взлом");
        added.setTitle("изменено снаружи");
        assertEquals("S3cr3t!pass", vault.get(added.getId()).getPassword());
        assertEquals("Почта", vault.get(added.getId()).getTitle());
    }

    /** При ошибке записи на диск изменение в памяти откатывается, файл остаётся прежним. */
    @Test
    public void failedWriteRollsBackAdd() throws Exception {
        vault.create(MASTER);
        vault.add(sample("Почта"));
        storage.setFailOnWrite(true);
        try {
            vault.add(sample("Банк"));
            fail("Ожидалось IOException");
        } catch (IOException expected) {
            // ok
        }
        assertEquals(1, vault.size());

        storage.setFailOnWrite(false);
        vault.lock();
        vault.unlock(MASTER);
        assertEquals(1, vault.size());
    }

    @Test
    public void failedWriteRollsBackDelete() throws Exception {
        vault.create(MASTER);
        PasswordEntry added = vault.add(sample("Почта"));
        storage.setFailOnWrite(true);
        try {
            vault.delete(added.getId());
            fail("Ожидалось IOException");
        } catch (IOException expected) {
            // ok
        }
        assertNotNull(vault.get(added.getId()));
    }

    // ---------------------------------------------------------------- смена пароля и сброс

    @Test
    public void changeMasterPasswordKeepsEntries() throws Exception {
        vault.create(MASTER);
        vault.add(sample("Почта"));
        char[] newMaster = "NewMaster#2027".toCharArray();
        vault.changeMasterPassword(MASTER, newMaster);
        vault.lock();
        try {
            vault.unlock(MASTER);
            fail("Старый пароль не должен подходить");
        } catch (WrongMasterPasswordException expected) {
            // ok
        }
        vault.unlock(newMaster);
        assertEquals(1, vault.size());
    }

    @Test(expected = WrongMasterPasswordException.class)
    public void changeMasterPasswordRequiresCorrectCurrent() throws Exception {
        vault.create(MASTER);
        vault.changeMasterPassword("Wrong#2026".toCharArray(), "NewMaster#2027".toCharArray());
    }

    @Test
    public void resetDeletesVault() throws Exception {
        vault.create(MASTER);
        vault.reset();
        assertFalse(vault.isCreated());
        assertFalse(vault.isUnlocked());
    }
}
