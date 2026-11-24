package ru.pm01.passwordmanager.core.storage;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import ru.pm01.passwordmanager.core.crypto.VaultFormatException;
import ru.pm01.passwordmanager.core.model.Category;
import ru.pm01.passwordmanager.core.model.PasswordEntry;

/** Тесты сериализации. */
public class VaultSerializerTest {

    private final VaultSerializer serializer = new VaultSerializer();

    @Test
    public void roundTripPreservesAllFields() throws Exception {
        PasswordEntry a = new PasswordEntry("id-1", "Почта", "ivan@mail.ru", "S3cr3t!",
                "https://mail.ru", "Основной ящик", Category.EMAIL, 1000L, 2000L);
        PasswordEntry b = new PasswordEntry("id-2", "Steam", "gamer", "p@ss word",
                "", "", Category.GAMES, 3000L, 4000L);
        List<PasswordEntry> restored = serializer.deserialize(serializer.serialize(Arrays.asList(a, b)));
        assertEquals(Arrays.asList(a, b), restored);
    }

    /** Символы-разделители формата («;», перевод строки) и эмодзи внутри данных не ломают загрузку. */
    @Test
    public void specialCharactersSurvive() throws Exception {
        PasswordEntry e = new PasswordEntry("id-3", "a;b;c", "x\ny", "pa;ss\n\r\t",
                "https://example.com/?a=1;b=2", "Строка 1\nСтрока 2 🔑 | ; =", Category.OTHER, 1L, 2L);
        List<PasswordEntry> restored = serializer.deserialize(serializer.serialize(Collections.singletonList(e)));
        assertEquals(1, restored.size());
        assertEquals(e, restored.get(0));
    }

    @Test
    public void emptyListRoundTrip() throws Exception {
        assertTrue(serializer.deserialize(serializer.serialize(Collections.emptyList())).isEmpty());
    }

    @Test(expected = VaultFormatException.class)
    public void unknownHeaderIsRejected() throws Exception {
        serializer.deserialize("PMDATA;99\n".getBytes(StandardCharsets.UTF_8));
    }

    @Test(expected = VaultFormatException.class)
    public void wrongFieldCountIsRejected() throws Exception {
        serializer.deserialize("PMDATA;1\naWQ=;dGl0bGU=\n".getBytes(StandardCharsets.UTF_8));
    }

    @Test(expected = VaultFormatException.class)
    public void brokenBase64IsRejected() throws Exception {
        serializer.deserialize("PMDATA;1\n@@@;a;a;a;a;a;GENERAL;1;2\n".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void unknownCategoryBecomesOther() throws Exception {
        PasswordEntry e = new PasswordEntry("id", "t", "", "p", "", "", Category.WORK, 1L, 1L);
        String text = new String(serializer.serialize(Collections.singletonList(e)), StandardCharsets.UTF_8)
                .replace("WORK", "SPACESHIP");
        PasswordEntry restored = serializer.deserialize(text.getBytes(StandardCharsets.UTF_8)).get(0);
        assertEquals(Category.OTHER, restored.getCategory());
    }
}
