package ru.pm01.passwordmanager;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.SystemClock;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Arrays;

import ru.pm01.passwordmanager.core.crypto.VaultFormatException;
import ru.pm01.passwordmanager.core.crypto.WrongMasterPasswordException;
import ru.pm01.passwordmanager.core.vault.PasswordVault;

/**
 * Экран входа: создание хранилища при первом запуске или разблокировка мастер-паролем.
 */
public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "PasswordManager";
    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCKOUT_MS = 30_000;

    private PasswordManagerApp app;
    private PasswordVault vault;
    private boolean createMode;

    private TextView subtitle;
    private TextInputLayout masterLayout;
    private TextInputLayout confirmLayout;
    private TextInputEditText masterInput;
    private TextInputEditText confirmInput;
    private LinearProgressIndicator strengthBar;
    private TextView strengthText;
    private MaterialButton actionButton;
    private MaterialButton resetButton;
    private ProgressBar progress;
    private CountDownTimer lockoutTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        app = PasswordManagerApp.get(this);
        vault = app.getVault();
        if (vault.isUnlocked()) {          // хранилище уже открыто - сразу к списку
            openMain();
            return;
        }
        setContentView(R.layout.activity_login);

        subtitle = findViewById(R.id.subtitle_text);
        masterLayout = findViewById(R.id.master_layout);
        confirmLayout = findViewById(R.id.confirm_layout);
        masterInput = findViewById(R.id.master_input);
        confirmInput = findViewById(R.id.confirm_input);
        strengthBar = findViewById(R.id.strength_bar);
        strengthText = findViewById(R.id.strength_text);
        actionButton = findViewById(R.id.action_button);
        resetButton = findViewById(R.id.reset_button);
        progress = findViewById(R.id.progress);

        actionButton.setOnClickListener(v -> submit());
        resetButton.setOnClickListener(v -> confirmReset());
        masterInput.addTextChangedListener(new SimpleWatcher(() -> {
            masterLayout.setError(null);
            if (createMode) {
                StrengthUi.show(text(masterInput), strengthBar, strengthText);
            }
        }));
        confirmInput.addTextChangedListener(new SimpleWatcher(() -> confirmLayout.setError(null)));
        TextView.OnEditorActionListener done = (v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        };
        masterInput.setOnEditorActionListener(done);
        confirmInput.setOnEditorActionListener(done);

        applyMode();
    }

    private void applyMode() {
        createMode = !vault.isCreated();
        int visibility = createMode ? View.VISIBLE : View.GONE;
        confirmLayout.setVisibility(visibility);
        strengthBar.setVisibility(visibility);
        strengthText.setVisibility(visibility);
        resetButton.setVisibility(createMode ? View.GONE : View.VISIBLE);
        subtitle.setText(createMode ? R.string.login_create_hint : R.string.login_unlock_hint);
        actionButton.setText(createMode ? R.string.action_create_vault : R.string.action_unlock);
        masterInput.setImeOptions(createMode ? EditorInfo.IME_ACTION_NEXT : EditorInfo.IME_ACTION_DONE);
        checkLockout();
    }

    private void submit() {
        if (!actionButton.isEnabled()) {
            return;
        }
        Editable masterText = masterInput.getText();
        if (masterText == null || masterText.length() == 0) {
            masterLayout.setError(getString(R.string.error_master_empty));
            return;
        }
        if (createMode) {
            if (masterText.length() < PasswordVault.MIN_MASTER_LENGTH) {
                masterLayout.setError(getString(R.string.error_master_short, PasswordVault.MIN_MASTER_LENGTH));
                return;
            }
            if (!masterText.toString().equals(text(confirmInput))) {
                confirmLayout.setError(getString(R.string.error_master_mismatch));
                return;
            }
        }
        // Пароль копируется в char[], который затираем сразу после использования
        char[] password = new char[masterText.length()];
        masterText.getChars(0, masterText.length(), password, 0);
        setBusy(true);
        final boolean creating = createMode;
        final long started = SystemClock.elapsedRealtime();
        app.runAsync(() -> {
            try {
                if (creating) {
                    vault.create(password);
                } else {
                    vault.unlock(password);
                }
                return Boolean.TRUE;
            } finally {
                Arrays.fill(password, '\0');
            }
        }, (ok, error) -> {
            // Замер времени операции (вычисление ключа PBKDF2 + чтение/запись файла)
            Log.i(TAG, (creating ? "create" : "unlock") + " took "
                    + (SystemClock.elapsedRealtime() - started) + " ms");
            if (isFinishing() || isDestroyed()) {
                return;
            }
            setBusy(false);
            if (error == null) {
                app.setFailedAttempts(0);
                clearInputs();
                openMain();
            } else if (error instanceof WrongMasterPasswordException) {
                onWrongPassword();
            } else if (error instanceof VaultFormatException) {
                masterLayout.setError(getString(R.string.error_vault_corrupted));
            } else if (error instanceof IllegalArgumentException) {
                masterLayout.setError(error.getMessage());
            } else {
                masterLayout.setError(getString(R.string.error_io, String.valueOf(error.getMessage())));
            }
        });
    }

    private void onWrongPassword() {
        // Сначала очищаем поле: TextWatcher сбрасывает ошибку, поэтому её выставляем после
        // (исправление BUG-003)
        if (masterInput.getText() != null) {
            masterInput.getText().clear();
        }
        int attempts = app.getFailedAttempts() + 1;
        app.setFailedAttempts(attempts);
        if (attempts >= MAX_ATTEMPTS) {
            app.setFailedAttempts(0);
            app.setLockoutUntil(SystemClock.elapsedRealtime() + LOCKOUT_MS);
            checkLockout();
        } else {
            masterLayout.setError(getString(R.string.error_wrong_master, MAX_ATTEMPTS - attempts));
        }
    }

    /** После 5 неудачных попыток ввод блокируется на 30 секунд. */
    private void checkLockout() {
        long left = app.getLockoutUntil() - SystemClock.elapsedRealtime();
        if (left <= 0) {
            actionButton.setEnabled(true);
            return;
        }
        actionButton.setEnabled(false);
        if (lockoutTimer != null) {
            lockoutTimer.cancel();
        }
        lockoutTimer = new CountDownTimer(left, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                masterLayout.setError(getString(R.string.error_lockout, (millisUntilFinished / 1000) + 1));
            }

            @Override
            public void onFinish() {
                masterLayout.setError(null);
                actionButton.setEnabled(true);
            }
        }.start();
    }

    private void confirmReset() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reset_title)
                .setMessage(R.string.reset_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (d, w) -> app.runAsync(() -> {
                    vault.reset();
                    return Boolean.TRUE;
                }, (ok, error) -> {
                    if (!isFinishing() && !isDestroyed()) {
                        clearInputs();
                        applyMode();
                    }
                }))
                .show();
    }

    private void setBusy(boolean busy) {
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        actionButton.setEnabled(!busy);
        masterInput.setEnabled(!busy);
        confirmInput.setEnabled(!busy);
    }

    private void clearInputs() {
        if (masterInput.getText() != null) masterInput.getText().clear();
        if (confirmInput.getText() != null) confirmInput.getText().clear();
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    @Override
    protected void onDestroy() {
        if (lockoutTimer != null) {
            lockoutTimer.cancel();
        }
        super.onDestroy();
    }

    private static String text(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString();
    }

    /** Упрощённый TextWatcher: реагируем только на изменение текста. */
    static final class SimpleWatcher implements TextWatcher {
        private final Runnable onChange;

        SimpleWatcher(Runnable onChange) {
            this.onChange = onChange;
        }

        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }

        @Override
        public void afterTextChanged(Editable s) {
            onChange.run();
        }
    }
}
