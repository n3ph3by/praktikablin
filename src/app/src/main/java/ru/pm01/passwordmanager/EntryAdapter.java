package ru.pm01.passwordmanager;

import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import ru.pm01.passwordmanager.core.crypto.PasswordMasker;
import ru.pm01.passwordmanager.core.model.PasswordEntry;

/**
 * Адаптер списка учётных записей на главном экране.
 */
final class EntryAdapter extends RecyclerView.Adapter<EntryAdapter.Holder> {

    interface Listener {
        void onEntryClick(PasswordEntry entry);
        void onCopyPassword(PasswordEntry entry);
    }

    private static final int[] AVATAR_COLORS = {
            0xFF1E5AA8, 0xFF00897B, 0xFF6A1B9A, 0xFFC62828,
            0xFFEF6C00, 0xFF2E7D32, 0xFF37474F, 0xFFAD1457
    };

    private final List<PasswordEntry> items = new ArrayList<>();
    private final Listener listener;

    EntryAdapter(Listener listener) {
        this.listener = listener;
    }

    void submit(List<PasswordEntry> entries) {
        items.clear();
        items.addAll(entries);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_entry, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        PasswordEntry e = items.get(position);
        h.title.setText(e.getTitle());
        h.login.setText(e.getLogin().isEmpty() ? h.itemView.getContext().getString(R.string.no_login) : e.getLogin());
        h.meta.setText(e.getCategory().getDisplayName() + "  ·  " + PasswordMasker.mask(e.getPassword()));

        String letter = e.getTitle().isEmpty() ? "?" : e.getTitle().substring(0, 1).toUpperCase(Locale.getDefault());
        h.avatar.setText(letter);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(AVATAR_COLORS[Math.abs(e.getTitle().hashCode() % AVATAR_COLORS.length)]);
        h.avatar.setBackground(circle);

        h.itemView.setOnClickListener(v -> listener.onEntryClick(e));
        h.copy.setOnClickListener(v -> listener.onCopyPassword(e));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView avatar;
        final TextView title;
        final TextView login;
        final TextView meta;
        final ImageButton copy;

        Holder(View v) {
            super(v);
            avatar = v.findViewById(R.id.entry_avatar);
            title = v.findViewById(R.id.entry_title);
            login = v.findViewById(R.id.entry_login);
            meta = v.findViewById(R.id.entry_meta);
            copy = v.findViewById(R.id.copy_button);
        }
    }
}
