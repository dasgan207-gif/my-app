package com.superhub.manager.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputLayout;
import com.superhub.manager.R;
import com.superhub.manager.data.Prefs;
import com.superhub.manager.data.Server;
import com.superhub.manager.net.Api;

public class AuthActivity extends AppCompatActivity {
    private LinearLayout form;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_auth);
        form = findViewById(R.id.form);
        TabLayout tabs = findViewById(R.id.tabs);
        tabs.addTab(tabs.newTab().setText("Войти"));
        tabs.addTab(tabs.newTab().setText("Регистрация"));
        tabs.addOnTabSelectedListener(new TabListener(this::show));
        int start = state == null ? 0 : state.getInt("tab");
        if (start == 1) tabs.getTabAt(1).select();
        else show(0);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", ((TabLayout) findViewById(R.id.tabs)).getSelectedTabPosition());
    }

    private void show(int tab) {
        form.removeAllViews();
        TextInputLayout nick = Ui.input(form, "Ник", null);
        TextInputLayout password = Ui.secret(form, "Пароль", null);
        if (tab == 0) {
            Ui.button(form, "Войти", b -> login(b, nick, password));
        } else {
            ServerFields server = new ServerFields(form, null);
            Ui.button(form, "Зарегистрироваться", b -> register(b, nick, password, server));
        }
        Anim.stagger(form);
    }

    private void login(MaterialButton b, TextInputLayout nick, TextInputLayout password) {
        nick.setError(null);
        password.setError(null);
        if (!Prefs.exists(Ui.value(nick))) {
            Ui.fail(nick, "Профиль не найден на этом устройстве");
        } else if (!Prefs.login(Ui.value(nick), Ui.value(password))) {
            Ui.fail(password, "Неверный пароль");
        } else {
            check(b, Prefs.server(), this::enter, true);
        }
    }

    private void register(MaterialButton b, TextInputLayout nick, TextInputLayout password, ServerFields fields) {
        nick.setError(null);
        password.setError(null);
        Server server = fields.read();
        if (Ui.value(nick).length() < 2) Ui.fail(nick, "Минимум 2 символа");
        else if (Prefs.exists(Ui.value(nick))) Ui.fail(nick, "Такой профиль уже есть");
        else if (Ui.value(password).length() < 6) Ui.fail(password, "Минимум 6 символов");
        else if (server != null) {
            check(b, server, () -> {
                Prefs.register(Ui.value(nick), Ui.value(password), server);
                enter();
            }, false);
        }
    }

    /** GET /resources: проверка ключа и Server ID. */
    private void check(MaterialButton b, Server server, Runnable success, boolean allowAnyway) {
        CharSequence label = b.getText();
        b.setEnabled(false);
        b.setText("Проверяем…");
        Api.run(() -> new Api(server).get("/resources"), (json, error) -> {
            if (isDestroyed()) return;
            b.setEnabled(true);
            b.setText(label);
            if (error == null) {
                success.run();
            } else if (allowAnyway) {
                LinearLayout box = Ui.box(this);
                Ui.errorBlock(box, error);
                new MaterialAlertDialogBuilder(this).setView(box)
                        .setNegativeButton("Отмена", (d, w) -> Prefs.logout())
                        .setOnCancelListener(d -> Prefs.logout())
                        .setPositiveButton("Всё равно войти", (d, w) -> enter()).show();
            } else {
                Anim.shake(form);
                Ui.error(this, form, error);
            }
        });
    }

    @SuppressWarnings("deprecation")
    private void enter() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
        if (Anim.on()) overridePendingTransition(R.anim.slide_in, R.anim.fade_out);
    }

    /** Поля API-ключа, Server ID и выбор панели. */
    static final class ServerFields {
        private final TextInputLayout key;
        private final TextInputLayout id;
        private final MaterialButtonToggleGroup panels;
        private final int[] ids = new int[Prefs.PANELS.length];

        ServerFields(LinearLayout parent, Server current) {
            key = Ui.secret(parent, "API-ключ ptlc_...", current == null ? null : current.key);
            id = Ui.input(parent, "Server ID", current == null ? null : current.id);
            Ui.header(parent, "Панель");
            panels = new MaterialButtonToggleGroup(parent.getContext());
            panels.setOrientation(LinearLayout.VERTICAL);
            panels.setSingleSelection(true);
            panels.setSelectionRequired(true);
            for (int i = 0; i < ids.length; i++) {
                MaterialButton b = new MaterialButton(parent.getContext(), null,
                        com.google.android.material.R.attr.materialButtonOutlinedStyle);
                ids[i] = android.view.View.generateViewId();
                b.setId(ids[i]);
                b.setText(Prefs.PANELS[i].replace("https://", ""));
                b.setAllCaps(false);
                panels.addView(b, new LinearLayout.LayoutParams(-1, Ui.dp(parent.getContext(), 52)));
            }
            panels.check(current != null && current.panel.equals(Prefs.PANELS[1]) ? ids[1] : ids[0]);
            parent.addView(panels, new LinearLayout.LayoutParams(-1, -2));
        }

        /** null, если есть ошибки (они уже показаны). */
        Server read() {
            key.setError(null);
            id.setError(null);
            Server s = new Server(Prefs.PANELS[panels.getCheckedButtonId() == ids[1] ? 1 : 0],
                    Ui.value(id), Ui.value(key));
            String error = s.validate();
            if (error == null) return s;
            Ui.fail(error.startsWith("Server") ? id : key, error);
            return null;
        }
    }
}
