package ru.pm01.passwordmanager.core.crypto;

import javax.crypto.SecretKey;

/**
 * Абстракция шифрования хранилища (принцип инверсии зависимостей, буква D в SOLID):
 * {@code PasswordVault} зависит от интерфейса, а не от конкретного алгоритма.
 */
public interface CryptoService {

    /** Новые параметры ключа: случайная соль и число итераций PBKDF2. */
    KeyParams newKeyParams();

    /** Читает параметры ключа из заголовка зашифрованного контейнера. */
    KeyParams readKeyParams(byte[] container) throws VaultFormatException;

    /** Получает ключ шифрования из мастер-пароля. */
    SecretKey deriveKey(char[] masterPassword, KeyParams params);

    /** Шифрует данные; результат - контейнер «заголовок + шифртекст». */
    byte[] encrypt(byte[] plaintext, SecretKey key, KeyParams params);

    /** Расшифровывает контейнер. Неверный ключ или подмена данных - {@link WrongMasterPasswordException}. */
    byte[] decrypt(byte[] container, SecretKey key) throws WrongMasterPasswordException, VaultFormatException;
}
