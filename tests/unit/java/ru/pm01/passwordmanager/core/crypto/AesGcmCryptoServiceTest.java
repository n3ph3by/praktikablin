package ru.pm01.passwordmanager.core.crypto;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.fail;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import javax.crypto.SecretKey;

import org.junit.Test;

/** Тесты шифрования AES-256-GCM + PBKDF2. */
public class AesGcmCryptoServiceTest {

    /** Малое число итераций ускоряет тесты; алгоритм тот же. */
    private final AesGcmCryptoService crypto = new AesGcmCryptoService(1_000);
    private final byte[] plain = "Логин: ivan; Пароль: S3cr3t!".getBytes(StandardCharsets.UTF_8);

    @Test
    public void encryptThenDecryptReturnsOriginal() throws Exception {
        KeyParams p = crypto.newKeyParams();
        SecretKey key = crypto.deriveKey("master-password".toCharArray(), p);
        byte[] container = crypto.encrypt(plain, key, p);
        assertArrayEquals(plain, crypto.decrypt(container, key));
    }

    @Test(expected = WrongMasterPasswordException.class)
    public void wrongPasswordIsDetected() throws Exception {
        KeyParams p = crypto.newKeyParams();
        byte[] container = crypto.encrypt(plain, crypto.deriveKey("right-password".toCharArray(), p), p);
        crypto.decrypt(container, crypto.deriveKey("wrong-password".toCharArray(), p));
    }

    @Test
    public void sameDataEncryptsDifferentlyEachTime() {
        KeyParams p = crypto.newKeyParams();
        SecretKey key = crypto.deriveKey("master-password".toCharArray(), p);
        assertFalse(Arrays.equals(crypto.encrypt(plain, key, p), crypto.encrypt(plain, key, p)));
    }

    @Test
    public void containerDoesNotContainPlaintext() {
        KeyParams p = crypto.newKeyParams();
        byte[] container = crypto.encrypt(plain, crypto.deriveKey("master-password".toCharArray(), p), p);
        String asText = new String(container, StandardCharsets.UTF_8);
        assertFalse(asText.contains("S3cr3t!"));
    }

    @Test
    public void modifiedCiphertextIsDetected() throws Exception {
        KeyParams p = crypto.newKeyParams();
        SecretKey key = crypto.deriveKey("master-password".toCharArray(), p);
        byte[] container = crypto.encrypt(plain, key, p);
        container[container.length - 1] ^= 0x01;
        expectWrongPassword(container, key);
    }

    @Test
    public void modifiedHeaderIsDetected() throws Exception {
        KeyParams p = crypto.newKeyParams();
        SecretKey key = crypto.deriveKey("master-password".toCharArray(), p);
        byte[] container = crypto.encrypt(plain, key, p);
        container[10] ^= 0x01;                                  // байт соли в заголовке (AAD)
        expectWrongPassword(container, key);
    }

    @Test
    public void keyParamsAreReadFromHeader() throws Exception {
        KeyParams p = crypto.newKeyParams();
        byte[] container = crypto.encrypt(plain, crypto.deriveKey("master-password".toCharArray(), p), p);
        KeyParams read = crypto.readKeyParams(container);
        assertArrayEquals(p.getSalt(), read.getSalt());
        assertEquals(1_000, read.getIterations());
    }

    @Test(expected = VaultFormatException.class)
    public void arbitraryFileIsRejected() throws Exception {
        crypto.readKeyParams("это не хранилище паролей, а обычный текст".getBytes(StandardCharsets.UTF_8));
    }

    @Test(expected = VaultFormatException.class)
    public void truncatedContainerIsRejected() throws Exception {
        KeyParams p = crypto.newKeyParams();
        SecretKey key = crypto.deriveKey("master-password".toCharArray(), p);
        byte[] container = crypto.encrypt(plain, key, p);
        crypto.decrypt(Arrays.copyOf(container, AesGcmCryptoService.HEADER_LENGTH + 5), key);
    }

    @Test(expected = IllegalArgumentException.class)
    public void tooFewIterationsAreRejected() {
        new AesGcmCryptoService(10);
    }

    @Test
    public void cyrillicMasterPasswordWorks() throws Exception {
        KeyParams p = crypto.newKeyParams();
        SecretKey key = crypto.deriveKey("СекретныйКлюч2026".toCharArray(), p);
        byte[] container = crypto.encrypt(plain, key, p);
        SecretKey again = crypto.deriveKey("СекретныйКлюч2026".toCharArray(), crypto.readKeyParams(container));
        assertArrayEquals(plain, crypto.decrypt(container, again));
    }

    private void expectWrongPassword(byte[] container, SecretKey key) throws Exception {
        try {
            crypto.decrypt(container, key);
            fail("Ожидалось WrongMasterPasswordException");
        } catch (WrongMasterPasswordException expected) {
            // ok
        }
    }
}
