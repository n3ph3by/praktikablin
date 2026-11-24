package ru.pm01.passwordmanager;

import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Arrays;
import java.util.List;

import ru.pm01.passwordmanager.core.crypto.WrongMasterPasswordException;
import ru.pm01.passwordmanager.core.model.Category;
import ru.pm01.passwordmanager.core.model.PasswordEntry;
import ru.pm01.passwordmanager.core.model.RussianPlural;
import ru.pm01.passwordmanager.core.vault.PasswordVault;

/**
 * Главный экран: список учётных записей, поиск и фильтр по категориям.
 */
public class MainActivity extends BaseVaultActivity implements EntryAdapter.Listener {

    private MaterialToolbar toolbar;
    private TextInputEditText searchInput;
    private ChipGroup chips;
    private TextView emptyText;
    private EntryAdapter adapter;
    private Category selectedCategory;   // null - все категории

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        searchInput = findViewById(R.id.search_input);
        chips = findViewById(R.id.category_chips);
        emptyText = findViewById(R.id.empty_text);
        RecyclerView list = findViewById(R.id.entry_list);
        FloatingActionButton fab = findViewById(R.id.add_button);

        adapter = new EntryAdapter(this);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        fab.setOnClickListener(v -> startActivity(new Intent(this, EntryEditActivity.class)));
        searchInput.addTextChangedListener(new LoginActivity.SimpleWatcher(this::refresh));

        buildCategoryChips();
    }

    private void buildCategoryChips() {
        LayoutInflater inflater = getLayoutInflater();
        Chip all = (Chip) inflater.inflate(R.layout.item_category_chip, chips, false);
        all.setText(R.string.category_all);
        all.setId(View.generateViewId());
        all.setTag(null);
        chips.addView(all);
        for (Category c : Category.values()) {
            Chip chip = (Chip) inflater.inflate(R.layout.item_category_chip, chips, false);
            chip.setText(c.getDisplayName());
            chip.setId(View.generateViewId());
            chip.setTag(c);
            chips.addView(chip);
        }
        chips.check(all.getId());
        chips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                selectedCategory = null;
            } else {
                Object tag = group.findViewById(checkedIds.get(0)).getTag();
                selectedCategory = tag instanceof Category ? (Category) tag : null;
            }
            refresh();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (vault().isUnlocked()) {
            refresh();
        }
    }

    private void refresh() {
        if (!isVaultReady()) {
            return;
        }
        String query = searchInput.getText() == null ? "" : searchInput.getText().toString();
        List<PasswordEntry> entries = vault().search(query, selectedCategory);
        adapter.submit(entries);
        int total = vault().size();
        toolbar.setSubtitle(RussianPlural.entries(total));
        boolean filtered = !query.trim().isEmpty() || selectedCategory != null;
        emptyText.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
        emptyText.setText(filtered ? R.string.empty_search : R.string.empty_vault);
    }

    @Override
    public void onEntryClick(PasswordEntry entry) {
        Intent i = new Intent(this, EntryDetailActivity.class);
        i.putExtra(EntryDetailActivity.EXTRA_ID, entry.getId());
        startActivity(i);
    }

    @Override
    public void onCopyPassword(PasswordEntry entry) {
        ClipboardHelper.copySensitive(this, getString(R.string.field_password), entry.getPassword());
    }

    // ------------------------------------------------------------ меню

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        boolean debuggable = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        menu.findItem(R.id.action_demo).setVisible(debuggable);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_generator) {
            startActivity(new Intent(this, GeneratorActivity.class));
            return true;
        } else if (id == R.id.action_lock) {
            vault().lock();
            goToLogin();
            return true;
        } else if (id == R.id.action_change_master) {
            showChangeMasterDialog();
            return true;
        } else if (id == R.id.action_demo) {
            addDemoEntries();
            return true;
        } else if (id == R.id.action_about) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.app_name)
                    .setMessage(R.string.about_text)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showChangeMasterDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_change_master, null);
        TextInputLayout currentLayout = view.findViewById(R.id.current_layout);
        TextInputLayout newLayout = view.findViewById(R.id.new_layout);
        TextInputEditText current = view.findViewById(R.id.current_input);
        TextInputEditText newPass = view.findViewById(R.id.new_input);
        TextInputEditText repeat = view.findViewById(R.id.repeat_input);

        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.change_master_title)
                .setView(view)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_save, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String n = String.valueOf(newPass.getText());
                    if (n.length() < PasswordVault.MIN_MASTER_LENGTH) {
                        newLayout.setError(getString(R.string.error_master_short, PasswordVault.MIN_MASTER_LENGTH));
                        return;
                    }
                    if (!n.equals(String.valueOf(repeat.getText()))) {
                        newLayout.setError(getString(R.string.error_master_mismatch));
                        return;
                    }
                    char[] oldChars = String.valueOf(current.getText()).toCharArray();
                    char[] newChars = n.toCharArray();
                    runAsync(() -> {
                        try {
                            vault().changeMasterPassword(oldChars, newChars);
                            return Boolean.TRUE;
                        } finally {
                            Arrays.fill(oldChars, '\0');
                            Arrays.fill(newChars, '\0');
                        }
                    }, (ok, error) -> {
                        if (error instanceof WrongMasterPasswordException) {
                            currentLayout.setError(getString(R.string.error_wrong_current));
                        } else if (error != null) {
                            newLayout.setError(error.getMessage());
                        } else {
                            dialog.dismiss();
                            Snackbar.make(toolbar, R.string.master_changed, Snackbar.LENGTH_LONG).show();
                        }
                    });
                }));
        dialog.show();
    }

    /** Демонстрационные записи - пункт меню виден только в отладочной сборке. */
    private void addDemoEntries() {
        List<PasswordEntry> demo = Arrays.asList(
                PasswordEntry.newEntry("Сбербанк Онлайн", "ivan.petrov", "Kx7#mQ2!vR9z", "https://online.sberbank.ru", "Вход по логину", Category.FINANCE),
                PasswordEntry.newEntry("Gmail", "ivan.petrov@gmail.com", "Qw!8nT4@pL2s", "https://mail.google.com", "", Category.EMAIL),
                PasswordEntry.newEntry("ВКонтакте", "+7 900 123-45-67", "vk_Secret#2026", "https://vk.com", "", Category.SOCIAL),
                PasswordEntry.newEntry("Госуслуги", "123-456-789 00", "Gos$uslugi!77", "https://www.gosuslugi.ru", "СНИЛС как логин", Category.OTHER),
                PasswordEntry.newEntry("Рабочий GitLab", "i.petrov", "GitLab#Dev2026", "https://gitlab.company.ru", "Нужен VPN", Category.WORK),
                PasswordEntry.newEntry("Steam", "ivan_gamer", "St3am!Play", "https://store.steampowered.com", "", Category.GAMES),
                PasswordEntry.newEntry("Ozon", "ivan.petrov@gmail.com", "0zon_Sh0p!", "https://www.ozon.ru", "", Category.SHOPPING));
        runAsync(() -> {
            for (PasswordEntry e : demo) {
                vault().add(e);
            }
            return demo.size();
        }, (count, error) -> {
            if (error != null) {
                Snackbar.make(toolbar, getString(R.string.error_io, error.getMessage()), Snackbar.LENGTH_LONG).show();
            }
            refresh();
        });
    }
}
