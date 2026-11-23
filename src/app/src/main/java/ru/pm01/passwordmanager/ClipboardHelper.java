package ru.pm01.passwordmanager;

import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PersistableBundle;
import android.widget.Toast;

/**
 * Копирование паролей в буфер обмена с автоматической очисткой.
 */
public final class ClipboardHelper {

    public static final long CLEAR_DELAY_MS = 30_000;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private ClipboardHelper() {
    }

    public static void copySensitive(Context context, String label, String text) {
        ClipboardManager cm = context.getSystemService(ClipboardManager.class);
        if (cm == null || text == null || text.isEmpty()) {
            return;
        }
        ClipData clip = ClipData.newPlainText(label, text);
        // Android 13+: помечаем данные как секретные - система не покажет их в превью буфера
        PersistableBundle extras = new PersistableBundle();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true);
        } else {
            extras.putBoolean("android.content.extra.IS_SENSITIVE", true);
        }
        clip.getDescription().setExtras(extras);
        cm.setPrimaryClip(clip);

        Context app = context.getApplicationContext();
        MAIN.postDelayed(() -> clearIfStillOurs(app, text), CLEAR_DELAY_MS);
        Toast.makeText(context, context.getString(R.string.copied_with_clear, label), Toast.LENGTH_SHORT).show();
    }

    /** Очищаем буфер, только если в нём всё ещё наш пароль (не трогаем то, что пользователь скопировал позже). */
    private static void clearIfStillOurs(Context context, String text) {
        ClipboardManager cm = context.getSystemService(ClipboardManager.class);
        if (cm == null) {
            return;
        }
        try {
            ClipData current = cm.getPrimaryClip();   // в фоне Android 10+ вернёт null
            boolean ours = current == null
                    || (current.getItemCount() > 0 && text.contentEquals(String.valueOf(current.getItemAt(0).getText())));
            if (!ours) {
                return;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                cm.clearPrimaryClip();
            } else {
                cm.setPrimaryClip(ClipData.newPlainText("", ""));
            }
        } catch (SecurityException ignored) {
            // нет доступа к буферу - ничего не делаем
        }
    }
}
