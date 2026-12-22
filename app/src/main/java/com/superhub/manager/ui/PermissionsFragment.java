package com.superhub.manager.ui;

import android.widget.LinearLayout;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;
import com.superhub.manager.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class PermissionsFragment extends Screen {
    private static final String NICK = "\\.?[A-Za-z0-9_]{2,16}";
    private static final String NODE = "[A-Za-z0-9_.*\\-]{1,100}";

    @Override
    protected void reload() {
        content.removeAllViews();
        Ui.title(content, "Права");
        gameForm();

        Ui.header(content, "Ваш доступ к серверу");
        LinearLayout mine = Ui.card(content);
        Ui.text(mine, "Загрузка…", 14);
        call(() -> api.get(""), (json, e) -> {
            mine.removeAllViews();
            if (e != null) {
                Ui.errorBlock(mine, e);
                return;
            }
            JSONObject meta = json.optJSONObject("meta");
            if (meta == null) meta = new JSONObject();
            boolean owner = meta.optBoolean("is_server_owner");
            Ui.text(mine, owner ? "Владелец: полный доступ" : "Саб-пользователь", 18);
            JSONArray list = meta.optJSONArray("user_permissions");
            StringBuilder b = new StringBuilder();
            for (int i = 0; list != null && i < list.length(); i++) b.append("• ").append(list.optString(i)).append('\n');
            Ui.text(mine, b.toString().trim(), 13);
        });

        Ui.header(content, "Саб-пользователи");
        LinearLayout users = new LinearLayout(requireContext());
        users.setOrientation(LinearLayout.VERTICAL);
        content.addView(users, new LinearLayout.LayoutParams(-1, -2));
        call(() -> api.get("/users"), (json, e) -> {
            if (e != null) {
                Ui.errorBlock(Ui.card(users), e);
                return;
            }
            for (JSONObject u : Ui.items(json)) {
                JSONArray p = u.optJSONArray("permissions");
                Ui.row(users, R.drawable.ic_person, Ui.str(u, "username"),
                        Ui.str(u, "email") + " · прав: " + (p == null ? 0 : p.length()), () -> userMenu(u));
            }
            Ui.button(users, "Пригласить пользователя", b -> Ui.form(requireContext(), "Email пользователя",
                    new String[]{"Email"}, null, v -> permissions(new JSONArray(),
                            chosen -> act(() -> api.post("/users", body("email", v[0], "permissions", chosen)),
                                    "Приглашение отправлено", true))));
            Anim.stagger(users);
        });
        Anim.stagger(content);
    }

    private void userMenu(JSONObject u) {
        String id = Ui.str(u, "uuid");
        Ui.choose(requireContext(), Ui.str(u, "email"), new String[]{"Изменить права", "Удалить доступ"}, i -> {
            if (i == 0) {
                permissions(u.optJSONArray("permissions"),
                        chosen -> act(() -> api.post("/users/" + id, body("permissions", chosen)), "Права сохранены", true));
            } else {
                Ui.confirm(requireContext(), SceneView.Scene.TRASH, "Удалить доступ?", Ui.str(u, "email"), () -> act(() -> {
                    api.delete("/users/" + id);
                    return null;
                }, "Доступ удалён", true));
            }
        });
    }

    /** Список разрешений берётся у самой панели. */
    private void permissions(JSONArray current, java.util.function.Consumer<JSONArray> save) {
        call(() -> api.client("/permissions"), (json, e) -> {
            if (e != null) {
                Ui.error(getActivity(), getView(), e);
                return;
            }
            List<String> all = new ArrayList<>();
            JSONObject a = json.optJSONObject("attributes");
            JSONObject groups = a == null ? null : a.optJSONObject("permissions");
            for (Iterator<String> g = groups == null ? null : groups.keys(); g != null && g.hasNext(); ) {
                String group = g.next();
                JSONObject keys = groups.optJSONObject(group).optJSONObject("keys");
                for (Iterator<String> k = keys.keys(); k.hasNext(); ) all.add(group + "." + k.next());
            }
            boolean[] checked = new boolean[all.size()];
            for (int i = 0; current != null && i < current.length(); i++) {
                int at = all.indexOf(current.optString(i));
                if (at >= 0) checked[at] = true;
            }
            new MaterialAlertDialogBuilder(requireContext()).setTitle("Разрешения")
                    .setMultiChoiceItems(all.toArray(new String[0]), checked, (d, i, on) -> checked[i] = on)
                    .setNegativeButton("Отмена", null)
                    .setPositiveButton("Сохранить", (d, w) -> {
                        JSONArray out = new JSONArray();
                        for (int i = 0; i < checked.length; i++) if (checked[i]) out.put(all.get(i));
                        save.accept(out);
                    }).show();
        });
    }

    private void gameForm() {
        Ui.header(content, "Быстрая выдача прав в игре");
        LinearLayout card = Ui.card(content);
        TextInputLayout nick = Ui.input(card, "Ник игрока", null);
        TextInputLayout node = Ui.input(card, "Группа или право LuckPerms", null);
        Ui.button(card, "Выдать OP", b -> game(nick, null, "op %s", "Выдать OP"));
        Ui.outlined(card, "Снять OP (deop)", b -> game(nick, null, "deop %s", "Снять OP"));
        Ui.button(card, "LP: добавить в группу", b -> game(nick, node, "lp user %s parent add %s", "Добавить в группу"));
        Ui.outlined(card, "LP: убрать из группы", b -> game(nick, node, "lp user %s parent remove %s", "Убрать из группы"));
        Ui.button(card, "LP: выдать право", b -> game(nick, node, "lp user %s permission set %s true", "Выдать право"));
        Ui.outlined(card, "LP: снять право", b -> game(nick, node, "lp user %s permission unset %s", "Снять право"));
    }

    private void game(TextInputLayout nick, TextInputLayout node, String format, String title) {
        nick.setError(null);
        String name = Ui.value(nick);
        // строгая проверка, чтобы в консоль нельзя было подставить лишнее
        if (!name.matches(NICK)) {
            Ui.fail(nick, "Ник: 2–16 латинских букв, цифр или _");
            return;
        }
        String value = "";
        if (node != null) {
            node.setError(null);
            value = Ui.value(node);
            if (!value.matches(NODE)) {
                Ui.fail(node, "Укажите группу или право без пробелов");
                return;
            }
        }
        String cmd = node == null ? String.format(format, name) : String.format(format, name, value);
        Ui.confirm(requireContext(), SceneView.Scene.SHIELD, title + "?", cmd,
                () -> act(() -> api.post("/command", body("command", cmd)), "Команда отправлена: " + cmd, false));
    }
}
