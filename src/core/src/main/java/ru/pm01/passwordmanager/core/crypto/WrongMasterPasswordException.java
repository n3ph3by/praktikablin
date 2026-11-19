package ru.pm01.passwordmanager.core.crypto;

/**
 * Неверный мастер-пароль (или файл хранилища был изменён посторонним).
 */
public class WrongMasterPasswordException extends Exception {

    public WrongMasterPasswordException() {
        super("Неверный мастер-пароль");
    }
}
