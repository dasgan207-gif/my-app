package com.superhub.manager.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;

import com.superhub.manager.R;

import org.json.JSONObject;

public class BackupsTab extends Screen {
    @Override
    protected void reload() {
        load(() -> api.get("/backups?per_page=50"), this::render);
    }

    private void render(JSONObject json) {
        Ui.button(content, "Создать бэкап", b -> Ui.form(requireContext(), "Новый бэкап",
                new String[]{"Название (необязательно)"}, null, v -> act(() -> api.post("/backups",
                        v[0].isEmpty() ? new JSONObject() : body("name", v[0])), "Бэкап создаётся", true)));
        Ui.outlined(content, "Обновить список", b -> reload());
        for (JSONObject x : Ui.items(json)) {
            boolean done = !x.isNull("completed_at");
            boolean ok = x.optBoolean("is_successful");
            String state = !done ? "создаётся…" : ok ? Ui.size(x.optLong("bytes")) : "ошибка";
            Ui.row(content, x.optBoolean("is_locked") ? R.drawable.ic_lock : R.drawable.ic_backup,
                    Ui.str(x, "name"), state + " · " + Ui.str(x, "created_at").replace('T', ' '), () -> menu(x));
        }
    }

    private void menu(JSONObject x) {
        String path = "/backups/" + Ui.str(x, "uuid");
        String[] actions = {"Скачать", "Восстановить", x.optBoolean("is_locked") ? "Разблокировать" : "Заблокировать", "Удалить"};
        Ui.choose(requireContext(), Ui.str(x, "name"), actions, i -> {
            if (i == 0) {
                call(() -> api.get(path + "/download"), (json, e) -> {
                    if (e != null) Ui.error(getActivity(), getView(), e);
                    else browse(json.optJSONObject("attributes").optString("url"));
                });
            } else if (i == 1) {
                Ui.confirm(requireContext(), SceneView.Scene.RESTORE, "Восстановить бэкап?",
                        "Файлы из бэкапа перезапишут текущие. Сервер должен быть остановлен.",
                        () -> act(() -> api.post(path + "/restore", body("truncate", false)), "Восстановление запущено", false));
            } else if (i == 2) {
                act(() -> api.post(path + "/lock", null), "Готово", true);
            } else {
                Ui.confirm(requireContext(), SceneView.Scene.TRASH, "Удалить бэкап?", Ui.str(x, "name"), () -> act(() -> {
                    api.delete(path);
                    return null;
                }, "Бэкап удалён", true));
            }
        });
    }

    private void browse(String url) {
        if (!url.startsWith("https://")) {
            Ui.snack(getView(), "Панель вернула небезопасную ссылку");
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Ui.copy(getView(), url);
        }
    }
}
