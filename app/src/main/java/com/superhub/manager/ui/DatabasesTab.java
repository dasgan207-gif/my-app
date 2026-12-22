package com.superhub.manager.ui;

import com.superhub.manager.R;

import org.json.JSONObject;

public class DatabasesTab extends Screen {
    @Override
    protected void reload() {
        load(() -> api.get("/databases?include=password"), this::render);
    }

    private void render(JSONObject json) {
        Ui.button(content, "Создать базу данных", b -> Ui.form(requireContext(), "Новая база",
                new String[]{"Имя базы", "Подключения с (% — отовсюду)"}, new String[]{"", "%"},
                v -> act(() -> api.post("/databases", body("database", v[0], "remote", v[1])), "База создана", true)));
        for (JSONObject x : Ui.items(json)) {
            Ui.row(content, R.drawable.ic_storage, Ui.str(x, "name"), Ui.str(x, "username"), () -> menu(x));
        }
    }

    private void menu(JSONObject x) {
        String path = "/databases/" + Ui.str(x, "id");
        JSONObject h = x.optJSONObject("host");
        String host = h == null ? "" : h.optString("address") + ":" + h.optInt("port");
        JSONObject rel = x.optJSONObject("relationships");
        JSONObject p = rel == null ? null : rel.optJSONObject("password");
        String password = p == null ? "" : Ui.str(p.optJSONObject("attributes"), "password");
        String[] actions = {"Копировать адрес", "Копировать логин", "Копировать пароль", "Сменить пароль", "Удалить"};
        Ui.choose(requireContext(), Ui.str(x, "name"), actions, i -> {
            if (i == 0) Ui.copy(getView(), host);
            else if (i == 1) Ui.copy(getView(), Ui.str(x, "username"));
            else if (i == 2) {
                if (password.isEmpty()) Ui.snack(getView(), "Нет разрешения на просмотр пароля");
                else Ui.copy(getView(), password);
            } else if (i == 3) {
                Ui.confirm(requireContext(), SceneView.Scene.KEY, "Сменить пароль?", "Плагины со старым паролем перестанут подключаться.",
                        () -> act(() -> api.post(path + "/rotate-password", null), "Пароль изменён", true));
            } else {
                Ui.confirm(requireContext(), SceneView.Scene.TRASH, "Удалить базу?", "Данные будут удалены безвозвратно.", () -> act(() -> {
                    api.delete(path);
                    return null;
                }, "База удалена", true));
            }
        });
    }
}
