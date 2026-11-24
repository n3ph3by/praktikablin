package ru.pm01.passwordmanager.core.storage;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** Тесты файлового хранилища. */
public class FileVaultStorageTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void doesNotExistInitially() {
        assertFalse(new FileVaultStorage(new File(tmp.getRoot(), "vault.pmv")).exists());
    }

    @Test
    public void writeThenReadReturnsSameBytes() throws Exception {
        FileVaultStorage s = new FileVaultStorage(new File(tmp.getRoot(), "vault.pmv"));
        byte[] data = {1, 2, 3, 4, 5};
        s.write(data);
        assertTrue(s.exists());
        assertArrayEquals(data, s.read());
    }

    @Test
    public void overwriteReplacesContent() throws Exception {
        FileVaultStorage s = new FileVaultStorage(new File(tmp.getRoot(), "vault.pmv"));
        s.write("старые данные".getBytes(StandardCharsets.UTF_8));
        s.write("новые".getBytes(StandardCharsets.UTF_8));
        assertArrayEquals("новые".getBytes(StandardCharsets.UTF_8), s.read());
    }

    @Test
    public void temporaryFileIsRemovedAfterWrite() throws Exception {
        File file = new File(tmp.getRoot(), "vault.pmv");
        new FileVaultStorage(file).write(new byte[]{42});
        assertFalse(new File(tmp.getRoot(), "vault.pmv.tmp").exists());
    }

    @Test
    public void createsMissingParentDirectories() throws Exception {
        File file = new File(tmp.getRoot(), "a/b/c/vault.pmv");
        new FileVaultStorage(file).write(new byte[]{7});
        assertTrue(file.isFile());
    }

    @Test
    public void deleteRemovesFile() throws Exception {
        FileVaultStorage s = new FileVaultStorage(new File(tmp.getRoot(), "vault.pmv"));
        s.write(new byte[]{1});
        s.delete();
        assertFalse(s.exists());
    }

    @Test
    public void emptyFileIsNotAVault() throws Exception {
        File file = tmp.newFile("vault.pmv");
        Files.write(file.toPath(), new byte[0]);
        assertFalse(new FileVaultStorage(file).exists());
    }
}
