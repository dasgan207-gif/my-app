package com.superhub.manager.ui;

import android.content.Intent;
import android.widget.LinearLayout;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputLayout;
import com.superhub.manager.data.LogStore;
import com.superhub.manager.data.Prefs;

public class AppSettingsFragment extends Screen {
    @Override
    protected void reload() {
        content.removeAllViews();
        Ui.header(content, "Тема");
        LinearLayout theme = Ui.card(content);
        String[] names = {"Системная", "Светлая", "Тёмная"};
        MaterialButtonToggleGroup group = new MaterialButtonToggleGroup(requireContext());
        group.setSingleSelection(true);
        group.setSelectionRequired(true);
        for (int i = 0; i < names.length; i++) {
            int mode = i;
            MaterialButton b = new MaterialButton(requireContext(), null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            b.setId(android.view.View.generateViewId());
            b.setText(names[i]);
            b.setPadding(0, 0, 0, 0);
            group.addView(b, new LinearLayout.LayoutParams(0, Ui.dp(requireContext(), 52), 1f));
            if (Prefs.theme() == i) group.check(b.getId());
            b.setOnClickListener(v -> {
                if (Prefs.theme() != mode) Prefs.setTheme(mode);
            });
        }
        theme.addView(group, new LinearLayout.LayoutParams(-1, -2));
        Ui.toggle(theme, "Цвета из обоев (Android 12+)", Prefs.flag(Prefs.DYNAMIC, false), on -> {
            Prefs.setFlag(Prefs.DYNAMIC, on);
            requireActivity().recreate();
        });

        Ui.header(content, "Анимации");
        Ui.row(content, com.superhub.manager.R.drawable.ic_play_arrow, "Анимации 2.0",
                "Сравнить старые и новые, включить", () -> startActivity(
                        new Intent(requireContext(), SettingsActivity.class).putExtra("page", SettingsActivity.ANIMATIONS)));

        Ui.header(content, "Цветовая тема");
        LinearLayout colors = Ui.card(content);
        if (Prefs.flag(Prefs.DYNAMIC, false)) {
            Ui.text(colors, "Выбор темы отключит «Цвета из обоев».", 13);
        }
        for (int i = 0; i < Palette.NAMES.length; i++) {
            int palette = i;
            MaterialButton b = Palette.index() == i ? Ui.button(colors, "✓  " + Palette.NAMES[i], x -> pick(palette))
                    : Ui.outlined(colors, Palette.NAMES[i], x -> pick(palette));
            android.graphics.drawable.GradientDrawable dot = new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                    i == 3 ? new int[]{0xFFD32F2F, 0xFFF57C00, 0xFFFBC02D}
                            : new int[]{Palette.SWATCH[i], Palette.SWATCH[i]});
            dot.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            dot.setSize(Ui.dp(requireContext(), 24), Ui.dp(requireContext(), 24));
            dot.setStroke(Ui.dp(requireContext(), 2), 0xFFFFFFFF);
            b.setIcon(dot);
            b.setIconTint(null);
        }

        Ui.header(content, "Консоль");
        LinearLayout console = Ui.card(content);
        Ui.toggle(console, "Сохранять консоль", Prefs.flag(Prefs.SAVE_LOGS, true),
                on -> Prefs.setFlag(Prefs.SAVE_LOGS, on));
        int hours = Prefs.number(Prefs.KEEP_HOURS, 72);
        Ui.outlined(console, "Хранить лог: " + hours + " ч", b -> {
            String[] labels = new String[LogStore.HOURS.length];
            for (int i = 0; i < labels.length; i++) labels[i] = LogStore.HOURS[i] + " часов";
            Ui.choose(requireContext(), "Сколько хранить", labels, i -> {
                Prefs.setNumber(Prefs.KEEP_HOURS, LogStore.HOURS[i]);
                reload();
            });
        });
        Ui.toggle(console, "Помощник команд", Prefs.flag(Prefs.HINTS, true),
                on -> Prefs.setFlag(Prefs.HINTS, on));
        Ui.outlined(console, "Очистить сохранённые логи", b -> Ui.confirm(requireContext(), SceneView.Scene.TRASH, "Очистить логи?",
                "Все сохранённые записи будут удалены.", () -> {
                    LogStore.clearAll(requireContext());
                    Ui.snack(getView(), "Логи очищены");
                }));

        Ui.header(content, "Аккаунт " + Prefs.nick());
        LinearLayout account = Ui.card(content);
        TextInputLayout old = Ui.secret(account, "Текущий пароль", null);
        TextInputLayout next = Ui.secret(account, "Новый пароль", null);
        Ui.button(account, "Сменить пароль", b -> {
            old.setError(null);
            next.setError(null);
            if (Ui.value(next).length() < 6) {
                Ui.fail(next, "Минимум 6 символов");
            } else if (!Prefs.changePassword(Ui.value(old), Ui.value(next))) {
                Ui.fail(old, "Неверный пароль");
            } else {
                old.getEditText().setText("");
                next.getEditText().setText("");
                Ui.snack(getView(), "Пароль изменён");
            }
        });
        Ui.outlined(account, "Выйти из аккаунта", b -> Ui.confirm(requireContext(), SceneView.Scene.LOGOUT, "Выйти?",
                "Профиль останется на устройстве.", () -> {
                    Prefs.logout();
                    startActivity(new Intent(requireContext(), AuthActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                }));
        Anim.stagger(content);
    }

    private void pick(int palette) {
        Prefs.setNumber(Prefs.PALETTE, palette);
        Prefs.setFlag(Prefs.DYNAMIC, false);
        requireActivity().recreate();
    }
}
