package ru.pm01.passwordmanager.core.storage;

import java.io.IOException;

/**
 * Хранение в оперативной памяти. Используется в unit-тестах;
 * умеет имитировать ошибку записи (например, «нет места на диске»).
 */
public final class InMemoryVaultStorage implements VaultStorage {

    private byte[] data;
    private boolean failOnWrite;
    private int writeCount;

    public void setFailOnWrite(boolean failOnWrite) {
        this.failOnWrite = failOnWrite;
    }

    public int getWriteCount() {
        return writeCount;
    }

    /** Прямой доступ к сохранённым байтам (для проверок в тестах). */
    public byte[] getRawData() {
        return data == null ? null : data.clone();
    }

    public void setRawData(byte[] data) {
        this.data = data == null ? null : data.clone();
    }

    @Override
    public boolean exists() {
        return data != null && data.length > 0;
    }

    @Override
    public byte[] read() throws IOException {
        if (data == null) {
            throw new IOException("Хранилище пусто");
        }
        return data.clone();
    }

    @Override
    public void write(byte[] newData) throws IOException {
        if (failOnWrite) {
            throw new IOException("Имитация ошибки записи");
        }
        data = newData.clone();
        writeCount++;
    }

    @Override
    public void delete() {
        data = null;
    }
}
