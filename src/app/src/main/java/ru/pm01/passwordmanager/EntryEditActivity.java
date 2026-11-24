package ru.pm01.passwordmanager;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import ru.pm01.passwordmanager.core.generator.GeneratorOptions;
import ru.pm01.passwordmanager.core.generator.PasswordGenerator;
import ru.pm01.passwordmanager.core.model.Category;
import ru.pm01.passwordmanager.core.model.PasswordEntry;
import ru.pm01.passwordmanager.core.model.ValidationException;

/**
 * Добавление новой или редактирование существующей учётной записи.
 */
public class EntryEditActivity extends BaseVaultActivity {

    public static final String EXTRA_ID = "entry_id";

    private String entryId;              // null - новая запись
    private TextInputLayout titleLayout, passwordLayout;
    private TextInputEditText titleInput, loginInput, passwordInput, urlInput, noteInput;
    private MaterialAutoCompleteTextView categoryInput;
    private LinearProgressIndicator strengthBar;
    private TextView strengthText;
    private MaterialButton saveButton;
    private MaterialToolbar toolbar;
    private Category category = Category.GENERAL;

    private final PasswordGenerator generator = new PasswordGenerator();

    private final ActivityResultLauncher<Intent> pickPassword = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    passwordInput.setText(result.getData().getStringExtra(GeneratorActivity.EXTRA_PASSWORD));
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_entry_edit);
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        entryId = getIntent().getStringExtra(EXTRA_ID);
        // Заголовок задаём через Activity: после setSupportActionBar() прямой вызов
        // toolbar.setTitle() перезаписывается названием приложения (исправление BUG-002)
        setTitle(entryId == null ? R.string.title_new_entry : R.string.title_edit_entry);

        titleLayout = findViewById(R.id.title_layout);
        passwordLayout = findViewById(R.id.password_layout);
        titleInput = findViewById(R.id.title_input);
        loginInput = findViewById(R.id.login_input);
        passwordInput = findViewById(R.id.password_input);
        urlInput = findViewById(R.id.url_input);
        noteInput = findViewById(R.id.note_input);
        categoryInput = findViewById(R.id.category_input);
        strengthBar = findViewById(R.id.strength_bar);
        strengthText = findViewById(R.id.strength_text);
        saveButton = findViewById(R.id.save_button);

        String[] names = new String[Category.values().length];
        for (int i = 0; i < names.length; i++) {
            names[i] = Category.values()[i].getDisplayName();
        }
        categoryInput.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, names));
        categoryInput.setOnItemClickListener((parent, view, position, id) -> category = Category.values()[position]);

        titleInput.addTextChangedListener(new LoginActivity.SimpleWatcher(() -> titleLayout.setError(null)));
        passwordInput.addTextChangedListener(new LoginActivity.SimpleWatcher(() -> {
            passwordLayout.setError(null);
            StrengthUi.show(text(passwordInput), strengthBar, strengthText);
        }));

        findViewById(R.id.generate_button).setOnClickListener(v ->
                passwordInput.setText(generator.generate(GeneratorOptions.defaults())));
        findViewById(R.id.generator_settings_button).setOnClickListener(v -> {
            Intent i = new Intent(this, GeneratorActivity.class);
            i.putExtra(GeneratorActivity.EXTRA_PICK_MODE, true);
            pickPassword.launch(i);
        });
        saveButton.setOnClickListener(v -> save());

        if (savedInstanceState != null) {
            category = Category.fromName(savedInstanceState.getString("category"));
        } else if (entryId != null && vault().isUnlocked()) {
            PasswordEntry e = vault().get(entryId);
            if (e == null) {
                finish();
                return;
            }
            titleInput.setText(e.getTitle());
            loginInput.setText(e.getLogin());
            passwordInput.setText(e.getPassword());
            urlInput.setText(e.getUrl());
            noteInput.setText(e.getNote());
            category = e.getCategory();
        }
        categoryInput.setText(category.getDisplayName(), false);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("category", category.name());
    }

    private void save() {
        boolean ok = true;
        if (text(titleInput).trim().isEmpty()) {
            titleLayout.setError(getString(R.string.error_title_empty));
            ok = false;
        }
        if (text(passwordInput).isEmpty()) {
            passwordLayout.setError(getString(R.string.error_password_empty));
            ok = false;
        }
        if (!ok) {
            return;
        }
        PasswordEntry e;
        if (entryId == null) {
            e = PasswordEntry.newEntry(text(titleInput), text(loginInput), text(passwordInput),
                    text(urlInput), text(noteInput), category);
        } else {
            e = vault().get(entryId);
            if (e == null) {
                finish();
                return;
            }
            e.setTitle(text(titleInput));
            e.setLogin(text(loginInput));
            e.setPassword(text(passwordInput));
            e.setUrl(text(urlInput));
            e.setNote(text(noteInput));
            e.setCategory(category);
        }
        final PasswordEntry toSave = e;
        saveButton.setEnabled(false);
        runAsync(() -> entryId == null ? vault().add(toSave) : vault().update(toSave), (saved, error) -> {
            saveButton.setEnabled(true);
            if (error == null) {
                setResult(RESULT_OK);
                finish();
            } else if (error instanceof ValidationException) {
                Snackbar.make(toolbar, error.getMessage(), Snackbar.LENGTH_LONG).show();
            } else {
                Snackbar.make(toolbar, getString(R.string.error_io, String.valueOf(error.getMessage())),
                        Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private static String text(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString();
    }
}
