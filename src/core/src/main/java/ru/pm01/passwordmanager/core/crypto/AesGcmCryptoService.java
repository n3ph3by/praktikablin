package ru.pm01.passwordmanager.core.crypto;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Шифрование хранилища алгоритмом AES-256 в режиме GCM.
 * Ключ получается из мастер-пароля функцией PBKDF2-HMAC-SHA256.
 *
 * <pre>
 * Формат контейнера (файл vault.pmv):
 * +--------+-------------+----------+---------+-------------------------+
 * | "PMV1" | итерации    | соль     | IV      | шифртекст + тег GCM     |
 * | 4 байта| 4 байта int | 16 байт  | 12 байт | N + 16 байт             |
 * +--------+-------------+----------+---------+-------------------------+
 * </pre>
 * Заголовок (первые 36 байт) передаётся в GCM как AAD, поэтому его подмена
 * обнаруживается так же, как и подмена самих данных.
 */
public final class AesGcmCryptoService implements CryptoService {

    public static final int DEFAULT_ITERATIONS = 120_000;
    static final byte[] MAGIC = {'P', 'M', 'V', '1'};
    static final int SALT_LENGTH = 16;
    static final int IV_LENGTH = 12;
    static final int TAG_BITS = 128;
    static final int KEY_BITS = 256;
    static final int HEADER_LENGTH = MAGIC.length + Integer.BYTES + SALT_LENGTH + IV_LENGTH;
    static final int MIN_ITERATIONS = 1_000;
    static final int MAX_ITERATIONS = 10_000_000;

    private static final String CIPHER = "AES/GCM/NoPadding";
    private static final String KDF = "PBKDF2WithHmacSHA256";

    private final int iterations;
    private final SecureRandom random = new SecureRandom();

    public AesGcmCryptoService() {
        this(DEFAULT_ITERATIONS);
    }

    /** @param iterations число итераций PBKDF2 (в тестах можно уменьшить для скорости) */
    public AesGcmCryptoService(int iterations) {
        if (iterations < MIN_ITERATIONS || iterations > MAX_ITERATIONS) {
            throw new IllegalArgumentException("Недопустимое число итераций PBKDF2: " + iterations);
        }
        this.iterations = iterations;
    }

    @Override
    public KeyParams newKeyParams() {
        byte[] salt = new byte[SALT_LENGTH];
        random.nextBytes(salt);
        return new KeyParams(salt, iterations);
    }

    @Override
    public KeyParams readKeyParams(byte[] container) throws VaultFormatException {
        checkHeader(container);
        ByteBuffer buf = ByteBuffer.wrap(container, MAGIC.length, Integer.BYTES + SALT_LENGTH);
        int it = buf.getInt();
        if (it < MIN_ITERATIONS || it > MAX_ITERATIONS) {
            throw new VaultFormatException("Файл хранилища повреждён: недопустимое число итераций " + it);
        }
        byte[] salt = new byte[SALT_LENGTH];
        buf.get(salt);
        return new KeyParams(salt, it);
    }

    @Override
    public SecretKey deriveKey(char[] masterPassword, KeyParams params) {
        PBEKeySpec spec = new PBEKeySpec(masterPassword, params.getSalt(), params.getIterations(), KEY_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(KDF);
            byte[] keyBytes = factory.generateSecret(spec).getEncoded();
            try {
                return new SecretKeySpec(keyBytes, "AES");
            } finally {
                Arrays.fill(keyBytes, (byte) 0);
            }
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Алгоритм " + KDF + " недоступен", e);
        } finally {
            spec.clearPassword();
        }
    }

    @Override
    public byte[] encrypt(byte[] plaintext, SecretKey key, KeyParams params) {
        byte[] iv = new byte[IV_LENGTH];
        random.nextBytes(iv);                    // новый IV при каждом сохранении
        byte[] header = ByteBuffer.allocate(HEADER_LENGTH)
                .put(MAGIC)
                .putInt(params.getIterations())
                .put(params.getSalt())
                .put(iv)
                .array();
        try {
            Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(header);
            byte[] body = cipher.doFinal(plaintext);
            byte[] out = new byte[header.length + body.length];
            System.arraycopy(header, 0, out, 0, header.length);
            System.arraycopy(body, 0, out, header.length, body.length);
            return out;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Ошибка шифрования", e);
        }
    }

    @Override
    public byte[] decrypt(byte[] container, SecretKey key) throws WrongMasterPasswordException, VaultFormatException {
        checkHeader(container);
        if (container.length < HEADER_LENGTH + TAG_BITS / 8) {
            throw new VaultFormatException("Файл хранилища повреждён: данные обрезаны");
        }
        byte[] iv = Arrays.copyOfRange(container, HEADER_LENGTH - IV_LENGTH, HEADER_LENGTH);
        try {
            Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(container, 0, HEADER_LENGTH);
            return cipher.doFinal(container, HEADER_LENGTH, container.length - HEADER_LENGTH);
        } catch (AEADBadTagException e) {
            // Тег не совпал: неверный ключ (пароль) или данные были изменены.
            throw new WrongMasterPasswordException();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Ошибка расшифрования", e);
        }
    }

    private static void checkHeader(byte[] container) throws VaultFormatException {
        if (container == null || container.length < HEADER_LENGTH) {
            throw new VaultFormatException("Файл хранилища повреждён или имеет неверный формат");
        }
        for (int i = 0; i < MAGIC.length; i++) {
            if (container[i] != MAGIC[i]) {
                throw new VaultFormatException("Неизвестный формат файла хранилища");
            }
        }
    }
}
