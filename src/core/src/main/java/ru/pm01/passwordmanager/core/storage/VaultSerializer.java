package ru.pm01.passwordmanager.core.storage;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.List;

import ru.pm01.passwordmanager.core.crypto.VaultFormatException;
import ru.pm01.passwordmanager.core.model.Category;
import ru.pm01.passwordmanager.core.model.PasswordEntry;

/**
 * Преобразование списка записей в байты (до шифрования) и обратно.
 * <pre>
 * PMDATA;1
 * id;title;login;password;url;note;CATEGORY;createdAt;updatedAt
 * ...
 * </pre>
 * Текстовые поля кодируются Base64, поэтому символы «;», перевод строки
 * и любые символы Юникода внутри данных не нарушают формат.
 */
public final class VaultSerializer {

    static final String HEADER = "PMDATA;1";
    private static final String SEP = ";";
    private static final int FIELD_COUNT = 9;

    public byte[] serialize(Collection<PasswordEntry> entries) {
        StringBuilder sb = new StringBuilder(HEADER).append('\n');
        for (PasswordEntry e : entries) {
            sb.append(encode(e.getId())).append(SEP)
                    .append(encode(e.getTitle())).append(SEP)
                    .append(encode(e.getLogin())).append(SEP)
                    .append(encode(e.getPassword())).append(SEP)
                    .append(encode(e.getUrl())).append(SEP)
                    .append(encode(e.getNote())).append(SEP)
                    .append(e.getCategory().name()).append(SEP)
                    .append(e.getCreatedAt()).append(SEP)
                    .append(e.getUpdatedAt()).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public List<PasswordEntry> deserialize(byte[] data) throws VaultFormatException {
        String text = new String(data, StandardCharsets.UTF_8);
        String[] lines = text.split("\n");
        if (lines.length == 0 || !HEADER.equals(lines[0])) {
            throw new VaultFormatException("Неизвестная версия формата данных");
        }
        List<PasswordEntry> result = new ArrayList<>(lines.length - 1);
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i];
            if (line.isEmpty()) {
                continue;
            }
            String[] f = line.split(SEP, -1);
            if (f.length != FIELD_COUNT) {
                throw new VaultFormatException("Строка " + (i + 1) + ": ожидалось "
                        + FIELD_COUNT + " полей, найдено " + f.length);
            }
            try {
                result.add(new PasswordEntry(
                        decode(f[0]), decode(f[1]), decode(f[2]), decode(f[3]),
                        decode(f[4]), decode(f[5]), Category.fromName(f[6]),
                        Long.parseLong(f[7]), Long.parseLong(f[8])));
            } catch (IllegalArgumentException e) {   // ошибка Base64 или числа
                throw new VaultFormatException("Строка " + (i + 1) + " повреждена", e);
            }
        }
        return result;
    }

    private static String encode(String s) {
        return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String s) {
        return new String(Base64.getDecoder().decode(s), StandardCharsets.UTF_8);
    }
}
