package ru.pm01.passwordmanager.core.crypto;

import java.io.IOException;

/**
 * Файл хранилища повреждён или имеет неизвестный формат.
 */
public class VaultFormatException extends IOException {

    public VaultFormatException(String message) {
        super(message);
    }

    public VaultFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
