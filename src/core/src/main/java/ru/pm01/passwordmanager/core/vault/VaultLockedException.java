package ru.pm01.passwordmanager.core.vault;

/**
 * Попытка обратиться к данным заблокированного хранилища.
 */
public class VaultLockedException extends IllegalStateException {

    public VaultLockedException() {
        super("Хранилище заблокировано. Введите мастер-пароль.");
    }
}
