package ru.pm01.passwordmanager;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ru.pm01.passwordmanager.core.crypto.AesGcmCryptoService;
import ru.pm01.passwordmanager.core.storage.FileVaultStorage;
import ru.pm01.passwordmanager.core.vault.PasswordVault;

/**
 * Класс приложения: создаёт единственный экземпляр хранилища, фоновый поток
 * для тяжёлых операций (PBKDF2, шифрование, запись в файл) и следит за автоблокировкой.
 */
public class PasswordManagerApp extends Application {

    /** Через сколько миллисекунд после сворачивания приложение блокируется. */
    public static final long AUTO_LOCK_DELAY_MS = 30_000;
    public static final String VAULT_FILE_NAME = "vault.pmv";

    /** Задача, выполняемая в фоновом потоке. */
    public interface Task<T> {
        T run() throws Exception;
    }

    /** Результат фоновой задачи; вызывается в главном (UI) потоке. */
    public interface Callback<T> {
        void onResult(T result, Exception error);
    }

    private PasswordVault vault;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "vault-io");
        t.setPriority(Thread.NORM_PRIORITY - 1);
        return t;
    });
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable autoLock = () -> {
        if (vault != null) {
            vault.lock();
        }
    };

    // Защита от подбора мастер-пароля (переживает пересоздание экрана)
    private int failedAttempts;
    private long lockoutUntil;

    @Override
    public void onCreate() {
        super.onCreate();
        File file = new File(getFilesDir(), VAULT_FILE_NAME);   // внутреннее хранилище приложения
        vault = new PasswordVault(new FileVaultStorage(file), new AesGcmCryptoService());
        registerActivityLifecycleCallbacks(new AutoLockCallbacks());
    }

    public static PasswordManagerApp get(Activity activity) {
        return (PasswordManagerApp) activity.getApplication();
    }

    public PasswordVault getVault() {
        return vault;
    }

    /** Выполняет задачу в фоновом потоке и возвращает результат в UI-поток. */
    public <T> void runAsync(Task<T> task, Callback<T> callback) {
        ioExecutor.execute(() -> {
            T result = null;
            Exception error = null;
            try {
                result = task.run();
            } catch (Exception e) {
                error = e;
            }
            final T r = result;
            final Exception err = error;
            mainHandler.post(() -> callback.onResult(r, err));
        });
    }

    public int getFailedAttempts() { return failedAttempts; }
    public void setFailedAttempts(int failedAttempts) { this.failedAttempts = failedAttempts; }
    public long getLockoutUntil() { return lockoutUntil; }
    public void setLockoutUntil(long lockoutUntil) { this.lockoutUntil = lockoutUntil; }

    /**
     * Считает видимые экраны. Когда приложение уходит в фон (ни один экран не виден),
     * запускается таймер автоблокировки; при возврате до срабатывания таймер отменяется.
     */
    private final class AutoLockCallbacks implements ActivityLifecycleCallbacks {
        private int started;

        @Override
        public void onActivityStarted(Activity activity) {
            started++;
            mainHandler.removeCallbacks(autoLock);
        }

        @Override
        public void onActivityStopped(Activity activity) {
            started--;
            if (started <= 0 && !activity.isChangingConfigurations()) {
                mainHandler.postDelayed(autoLock, AUTO_LOCK_DELAY_MS);
            }
        }

        @Override public void onActivityCreated(Activity a, Bundle b) { }
        @Override public void onActivityResumed(Activity a) { }
        @Override public void onActivityPaused(Activity a) { }
        @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
        @Override public void onActivityDestroyed(Activity a) { }
    }
}
