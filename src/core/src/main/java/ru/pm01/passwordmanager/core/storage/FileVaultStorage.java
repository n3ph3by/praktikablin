package ru.pm01.passwordmanager.core.storage;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Objects;

/**
 * Хранение контейнера в локальном файле.
 * <p>
 * Чтобы сбой питания или завершение процесса во время записи не испортили хранилище,
 * запись выполняется в три шага:
 * <ol>
 *     <li>данные пишутся во временный файл {@code vault.pmv.tmp};</li>
 *     <li>вызывается {@code FileDescriptor.sync()} - системный вызов fsync(),
 *     гарантирующий, что данные физически сброшены из кэша ОС на накопитель;</li>
 *     <li>временный файл атомарно переименовывается в основной (системный вызов rename()).</li>
 * </ol>
 */
public final class FileVaultStorage implements VaultStorage {

    /** Ограничение размера защищает от чтения огромного файла в память. */
    public static final long MAX_FILE_SIZE = 16L * 1024 * 1024;

    private final File file;

    public FileVaultStorage(File file) {
        this.file = Objects.requireNonNull(file, "file");
    }

    public File getFile() {
        return file;
    }

    private File tempFile() {
        return new File(file.getAbsoluteFile().getParentFile(), file.getName() + ".tmp");
    }

    @Override
    public boolean exists() {
        return file.isFile() && file.length() > 0;
    }

    @Override
    public byte[] read() throws IOException {
        long size = file.length();
        if (size > MAX_FILE_SIZE) {
            throw new IOException("Файл хранилища слишком большой: " + size + " байт");
        }
        return Files.readAllBytes(file.toPath());
    }

    @Override
    public void write(byte[] data) throws IOException {
        File dir = file.getAbsoluteFile().getParentFile();
        if (dir != null && !dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("Не удалось создать каталог " + dir);
        }
        File tmp = tempFile();
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(data);
            out.flush();
            out.getFD().sync();
        }
        try {
            Files.move(tmp.toPath(), file.toPath(),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    @Override
    public void delete() throws IOException {
        Files.deleteIfExists(file.toPath());
        Files.deleteIfExists(tempFile().toPath());
    }
}
