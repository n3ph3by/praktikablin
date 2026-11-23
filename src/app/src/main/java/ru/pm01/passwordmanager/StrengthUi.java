package ru.pm01.passwordmanager;

import android.widget.TextView;

import com.google.android.material.progressindicator.LinearProgressIndicator;

import ru.pm01.passwordmanager.core.generator.PasswordStrength;
import ru.pm01.passwordmanager.core.generator.StrengthEvaluator;

/**
 * Отображение надёжности пароля: цветная полоска и подпись.
 */
final class StrengthUi {

    private static final int[] COLORS = {
            0xFFD32F2F,   // очень слабый - красный
            0xFFF57C00,   // слабый - оранжевый
            0xFFF9A825,   // средний - жёлтый
            0xFF7CB342,   // надёжный - светло-зелёный
            0xFF2E7D32    // очень надёжный - зелёный
    };
    private static final StrengthEvaluator EVALUATOR = new StrengthEvaluator();

    private StrengthUi() {
    }

    static void show(String password, LinearProgressIndicator bar, TextView label) {
        if (password == null || password.isEmpty()) {
            bar.setProgressCompat(0, true);
            label.setText("");
            return;
        }
        PasswordStrength s = EVALUATOR.evaluate(password);
        int color = COLORS[s.getScore()];
        bar.setIndicatorColor(color);
        bar.setProgressCompat((s.getScore() + 1) * 20, true);
        label.setTextColor(color);
        label.setText(label.getContext().getString(R.string.strength_label, s.getDisplayName()));
    }
}
