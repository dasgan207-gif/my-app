package com.superhub.manager.ui;

import android.widget.LinearLayout;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONObject;

public class GeneralTab extends Screen {
    @Override
    protected void reload() {
        load(() -> {
            JSONObject server = api.get("");
            try {
                server.put("account", api.client("/account").getJSONObject("attributes"));
            } catch (Exception ignored) {
                // без имени аккаунта остальная страница всё равно полезна
            }
            return server;
        }, this::render);
    }

    private void render(JSONObject json) {
        JSONObject a = json.optJSONObject("attributes");
        if (a == null) return;
        Ui.header(content, "Переименование");
        LinearLayout rename = Ui.card(content);
        TextInputLayout name = Ui.input(rename, "Название", Ui.str(a, "name"));
        TextInputLayout description = Ui.input(rename, "Описание", Ui.str(a, "description"));
        Ui.button(rename, "Сохранить", b -> {
            name.setError(null);
            if (Ui.value(name).isEmpty()) Ui.fail(name, "Введите название");
            else act(() -> api.post("/settings/rename",
                    body("name", Ui.value(name), "description", Ui.value(description))), "Сервер переименован", true);
        });

        Ui.header(content, "SFTP");
        LinearLayout sftp = Ui.card(content);
        JSONObject d = a.optJSONObject("sftp_details");
        JSONObject account = json.optJSONObject("account");
        String url = d == null ? "" : "sftp://" + Ui.str(d, "ip") + ":" + d.optInt("port");
        String user = account == null ? "" : Ui.str(account, "username") + "." + Ui.str(a, "identifier");
        Ui.text(sftp, "Адрес: " + url, 14).setTextIsSelectable(true);
        Ui.text(sftp, "Логин: " + user, 14).setTextIsSelectable(true);
        Ui.text(sftp, "Пароль: как от панели", 14);
        Ui.outlined(sftp, "Копировать адрес", b -> Ui.copy(getView(), url));
        Ui.outlined(sftp, "Копировать логин", b -> Ui.copy(getView(), user));

        Ui.header(content, "Информация");
        LinearLayout info = Ui.card(content);
        JSONObject limits = a.optJSONObject("limits");
        Ui.text(info, "ID: " + Ui.str(a, "uuid"), 13).setTextIsSelectable(true);
        Ui.text(info, "Узел: " + Ui.str(a, "node"), 13);
        Ui.text(info, "Образ: " + Ui.str(a, "docker_image"), 13);
        if (limits != null) {
            Ui.text(info, "Лимиты: RAM " + limits.optLong("memory") + " МБ, диск " + limits.optLong("disk")
                    + " МБ, CPU " + limits.optLong("cpu") + "% (0 — без лимита)", 13);
        }

        Ui.header(content, "Опасная зона");
        LinearLayout danger = Ui.card(content);
        Ui.text(danger, "Переустановка заново запускает установочный скрипт и может изменить или удалить файлы. Сделайте бэкап.", 14);
        Ui.outlined(danger, "Переустановить сервер", b -> reinstall());
    }

    private android.widget.ScrollView scroll(LinearLayout box) {
        android.widget.ScrollView s = new android.widget.ScrollView(requireContext());
        s.addView(box);
        return s;
    }

    private void reinstall() {
        LinearLayout box = Ui.box(requireContext());
        box.addView(new SceneView(requireContext(), SceneView.Scene.REINSTALL),
                new LinearLayout.LayoutParams(-1, Ui.dp(requireContext(), 140)));
        Ui.text(box, "Для подтверждения введите REINSTALL", 14);
        TextInputLayout confirm = Ui.input(box, "REINSTALL", null);
        new MaterialAlertDialogBuilder(requireContext()).setTitle("Переустановить сервер?").setView(scroll(box))
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Переустановить", (d, w) -> {
                    if (Ui.value(confirm).equals("REINSTALL")) {
                        act(() -> api.post("/settings/reinstall", null), "Переустановка запущена", false);
                    } else {
                        Ui.snack(getView(), "Отменено: слово введено неверно");
                    }
                }).show();
    }
}
