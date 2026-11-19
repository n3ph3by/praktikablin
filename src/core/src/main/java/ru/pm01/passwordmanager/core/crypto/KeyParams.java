package ru.pm01.passwordmanager.core.crypto;

/**
 * Параметры получения ключа из пароля: соль и число итераций PBKDF2.
 * Неизменяемый объект - массив соли копируется на входе и на выходе.
 */
public final class KeyParams {

    private final byte[] salt;
    private final int iterations;

    public KeyParams(byte[] salt, int iterations) {
        this.salt = salt.clone();
        this.iterations = iterations;
    }

    public byte[] getSalt() {
        return salt.clone();
    }

    public int getIterations() {
        return iterations;
    }
}
