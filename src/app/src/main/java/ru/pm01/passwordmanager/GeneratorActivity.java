package ru.pm01.passwordmanager;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.slider.Slider;

import ru.pm01.passwordmanager.core.generator.GeneratorOptions;
import ru.pm01.passwordmanager.core.generator.PasswordGenerator;

/**
 * Генератор паролей с настройкой длины и наборов символов.
 * Открывается из меню (просто сгенерировать и скопировать) или из формы записи
 * (режим выбора - кнопка «Использовать» возвращает пароль в форму).
 */
public class GeneratorActivity extends BaseVaultActivity {

    public static final String EXTRA_PICK_MODE = "pick_mode";
    public static final String EXTRA_PASSWORD = "password";
    private static final String STATE_PASSWORD = "generated";

    private final PasswordGenerator generator = new PasswordGenerator();
    private TextView passwordView, lengthLabel, strengthText;
    private LinearProgressIndicator strengthBar;
    private Slider lengthSlider;
    private MaterialSwitch upper, lower, digits, symbols, ambiguous;
    private String password = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generator);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        setTitle(R.string.action_generator);

        passwordView = findViewById(R.id.generated_password);
        lengthLabel = findViewById(R.id.length_label);
        strengthText = findViewById(R.id.strength_text);
        strengthBar = findViewById(R.id.strength_bar);
        lengthSlider = findViewById(R.id.length_slider);
        upper = findViewById(R.id.switch_upper);
        lower = findViewById(R.id.switch_lower);
        digits = findViewById(R.id.switch_digits);
        symbols = findViewById(R.id.switch_symbols);
        ambiguous = findViewById(R.id.switch_ambiguous);

        lengthSlider.setValueFrom(GeneratorOptions.MIN_LENGTH);
        lengthSlider.setValueTo(GeneratorOptions.MAX_LENGTH);
        lengthSlider.setValue(GeneratorOptions.DEFAULT_LENGTH);
        lengthSlider.addOnChangeListener((slider, value, fromUser) -> {
            updateLengthLabel();
            if (fromUser) {
                regenerate();
            }
        });

        CompoundButton.OnCheckedChangeListener groupListener = (button, checked) -> {
            if (!checked && countGroups() == 0) {      // нельзя выключить все наборы
                button.setChecked(true);
                Toast.makeText(this, R.string.error_no_groups, Toast.LENGTH_SHORT).show();
                return;
            }
            regenerate();
        };
        upper.setOnCheckedChangeListener(groupListener);
        lower.setOnCheckedChangeListener(groupListener);
        digits.setOnCheckedChangeListener(groupListener);
        symbols.setOnCheckedChangeListener(groupListener);
        ambiguous.setOnCheckedChangeListener((b, c) -> regenerate());

        MaterialButton useButton = findViewById(R.id.use_button);
        boolean pickMode = getIntent().getBooleanExtra(EXTRA_PICK_MODE, false);
        useButton.setVisibility(pickMode ? View.VISIBLE : View.GONE);
        useButton.setOnClickListener(v -> {
            setResult(RESULT_OK, new Intent().putExtra(EXTRA_PASSWORD, password));
            finish();
        });
        findViewById(R.id.regenerate_button).setOnClickListener(v -> regenerate());
        findViewById(R.id.copy_button).setOnClickListener(v ->
                ClipboardHelper.copySensitive(this, getString(R.string.field_password), password));

        updateLengthLabel();
        // Сгенерированный пароль сохраняется при повороте экрана
        if (savedInstanceState != null && savedInstanceState.getString(STATE_PASSWORD) != null) {
            password = savedInstanceState.getString(STATE_PASSWORD);
            showPassword();
        } else {
            regenerate();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_PASSWORD, password);
    }

    private int countGroups() {
        int n = 0;
        if (upper.isChecked()) n++;
        if (lower.isChecked()) n++;
        if (digits.isChecked()) n++;
        if (symbols.isChecked()) n++;
        return n;
    }

    private void updateLengthLabel() {
        lengthLabel.setText(getString(R.string.length_label, (int) lengthSlider.getValue()));
    }

    private void regenerate() {
        GeneratorOptions options = GeneratorOptions.defaults()
                .length((int) lengthSlider.getValue())
                .upper(upper.isChecked())
                .lower(lower.isChecked())
                .digits(digits.isChecked())
                .symbols(symbols.isChecked())
                .excludeAmbiguous(ambiguous.isChecked());
        password = generator.generate(options);
        showPassword();
    }

    private void showPassword() {
        passwordView.setText(password);
        StrengthUi.show(password, strengthBar, strengthText);
    }
}
