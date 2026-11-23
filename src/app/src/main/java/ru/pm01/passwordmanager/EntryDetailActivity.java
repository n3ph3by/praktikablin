package ru.pm01.passwordmanager;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import ru.pm01.passwordmanager.core.crypto.PasswordMasker;
import ru.pm01.passwordmanager.core.model.PasswordEntry;

/**
 * Карточка учётной записи: просмотр, показ/скрытие пароля, копирование, удаление.
 */
public class EntryDetailActivity extends BaseVaultActivity {

    public static final String EXTRA_ID = "entry_id";

    private String entryId;
    private PasswordEntry entry;
    private boolean passwordVisible;

    private MaterialToolbar toolbar;
    private TextView titleView, categoryView, loginView, passwordView, urlView, noteView, datesView, strengthText;
    private View urlRow, noteRow;
    private ImageButton toggleButton;
    private LinearProgressIndicator strengthBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_entry_detail);
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        entryId = getIntent().getStringExtra(EXTRA_ID);

        titleView = findViewById(R.id.detail_title);
        categoryView = findViewById(R.id.detail_category);
        loginView = findViewById(R.id.detail_login);
        passwordView = findViewById(R.id.detail_password);
        urlView = findViewById(R.id.detail_url);
        noteView = findViewById(R.id.detail_note);
        datesView = findViewById(R.id.detail_dates);
        urlRow = findViewById(R.id.url_row);
        noteRow = findViewById(R.id.note_row);
        toggleButton = findViewById(R.id.toggle_password);
        strengthBar = findViewById(R.id.strength_bar);
        strengthText = findViewById(R.id.strength_text);

        toggleButton.setOnClickListener(v -> {
            passwordVisible = !passwordVisible;
            showPassword();
        });
        findViewById(R.id.copy_login).setOnClickListener(v ->
                ClipboardHelper.copySensitive(this, getString(R.string.field_login), entry.getLogin()));
        findViewById(R.id.copy_password).setOnClickListener(v ->
                ClipboardHelper.copySensitive(this, getString(R.string.field_password), entry.getPassword()));
        findViewById(R.id.open_url).setOnClickListener(v -> openUrl());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isVaultReady()) {
            return;
        }
        entry = vault().get(entryId);
        if (entry == null) {          // запись удалена
            finish();
            return;
        }
        bind();
    }

    @Override
    protected void onPause() {
        super.onPause();
        passwordVisible = false;      // уходя с экрана, снова скрываем пароль
    }

    private void bind() {
        toolbar.setTitle(entry.getTitle());
        titleView.setText(entry.getTitle());
        categoryView.setText(entry.getCategory().getDisplayName());
        loginView.setText(entry.getLogin().isEmpty() ? getString(R.string.no_login) : entry.getLogin());
        urlRow.setVisibility(entry.getUrl().isEmpty() ? View.GONE : View.VISIBLE);
        urlView.setText(entry.getUrl());
        noteRow.setVisibility(entry.getNote().isEmpty() ? View.GONE : View.VISIBLE);
        noteView.setText(entry.getNote());
        DateFormat df = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("ru"));
        datesView.setText(getString(R.string.dates_format,
                df.format(new Date(entry.getCreatedAt())), df.format(new Date(entry.getUpdatedAt()))));
        StrengthUi.show(entry.getPassword(), strengthBar, strengthText);
        showPassword();
    }

    private void showPassword() {
        passwordView.setText(passwordVisible ? entry.getPassword() : PasswordMasker.mask(entry.getPassword()));
        toggleButton.setImageResource(passwordVisible ? R.drawable.ic_visibility_off : R.drawable.ic_visibility);
        toggleButton.setContentDescription(getString(passwordVisible ? R.string.action_hide : R.string.action_show));
    }

    private void openUrl() {
        String url = entry.getUrl();
        if (!url.contains("://")) {
            url = "https://" + url;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Snackbar.make(toolbar, R.string.error_no_browser, Snackbar.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_detail, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_edit) {
            Intent i = new Intent(this, EntryEditActivity.class);
            i.putExtra(EntryEditActivity.EXTRA_ID, entryId);
            startActivity(i);
            return true;
        } else if (item.getItemId() == R.id.action_delete) {
            confirmDelete();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_title)
                .setMessage(getString(R.string.delete_message, entry.getTitle()))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (d, w) -> runAsync(
                        () -> vault().delete(entryId),
                        (ok, error) -> {
                            if (error != null) {
                                Snackbar.make(toolbar, getString(R.string.error_io, error.getMessage()),
                                        Snackbar.LENGTH_LONG).show();
                            } else {
                                finish();
                            }
                        }))
                .show();
    }
}
