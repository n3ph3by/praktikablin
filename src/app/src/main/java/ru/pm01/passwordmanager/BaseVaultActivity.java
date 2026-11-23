package ru.pm01.passwordmanager;

import android.content.Intent;
import android.view.MenuItem;

import androidx.appcompat.app.AppCompatActivity;

import ru.pm01.passwordmanager.core.vault.PasswordVault;

/**
 * Базовый класс для экранов, работающих с открытым хранилищем.
 * Если хранилище заблокировано (например, сработала автоблокировка),
 * пользователь возвращается на экран ввода мастер-пароля.
 */
public abstract class BaseVaultActivity extends AppCompatActivity {

    protected PasswordVault vault() {
        return PasswordManagerApp.get(this).getVault();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!vault().isUnlocked()) {
            goToLogin();
        }
    }

    protected boolean isVaultReady() {
        return vault().isUnlocked() && !isFinishing() && !isDestroyed();
    }

    protected void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /** Фоновая задача; результат игнорируется, если экран уже закрыт. */
    protected <T> void runAsync(PasswordManagerApp.Task<T> task, PasswordManagerApp.Callback<T> callback) {
        PasswordManagerApp.get(this).runAsync(task, (result, error) -> {
            if (!isFinishing() && !isDestroyed()) {
                callback.onResult(result, error);
            }
        });
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            getOnBackPressedDispatcher().onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
