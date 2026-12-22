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
        Ui.toggle(theme, "Анимации", Prefs.flag(Prefs.ANIM, true), on -> Prefs.setFlag(Prefs.ANIM, on));

        Ui.header(content, "Консоль");
        LinearLayout console = Ui.card(content);
        Ui.toggle(console, "Сохранять консоль за прошедшие 72 часа", Prefs.flag(Prefs.SAVE_LOGS, true),
                on -> Prefs.setFlag(Prefs.SAVE_LOGS, on));
        Ui.outlined(console, "Очистить сохранённые логи", b -> Ui.confirm(requireContext(), "Очистить логи?",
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
        Ui.outlined(account, "Выйти из аккаунта", b -> Ui.confirm(requireContext(), "Выйти?",
                "Профиль останется на устройстве.", () -> {
                    Prefs.logout();
                    startActivity(new Intent(requireContext(), AuthActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                }));
        Anim.stagger(content);
    }
}
