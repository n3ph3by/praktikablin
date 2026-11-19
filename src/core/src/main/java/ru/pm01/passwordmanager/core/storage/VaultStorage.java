package ru.pm01.passwordmanager.core.storage;

import java.io.IOException;

/**
 * Место хранения зашифрованного контейнера (файл, память, облако...).
 * Интерфейс позволяет подменять реализацию в тестах.
 */
public interface VaultStorage {

    /** Есть ли сохранённое хранилище. */
    boolean exists();

    byte[] read() throws IOException;

    /** Запись должна быть атомарной: либо новые данные целиком, либо старые. */
    void write(byte[] data) throws IOException;

    void delete() throws IOException;
}
