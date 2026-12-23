package com.superhub.manager.ui;

import android.net.Uri;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;

import com.superhub.manager.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

public class PluginsTab extends Screen {
    private static final String DIR = "/plugins";
    private ActivityResultLauncher<String> picker;

    @Override
    public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        picker = registerForActivityResult(new ActivityResultContracts.GetMultipleContents(), this::picked);
    }

    private void picked(List<Uri> files) {
        upload(files, DIR);
    }

    @Override
    protected void reload() {
        load(() -> {
            try {
                return api.get("/files/list?directory=%2Fplugins");
            } catch (com.superhub.manager.net.ApiException e) {
                // папки plugins ещё нет: всё равно показываем кнопки загрузки
                if (e.code == 404 || e.code == 500) return new JSONObject();
                throw e;
            }
        }, this::render);
    }

    private void render(JSONObject json) {
        Ui.button(content, "Загрузить плагины (.jar)", b -> picker.launch("*/*"));
        Ui.outlined(content, "Скачать на сервер по ссылке", b -> Ui.form(requireContext(), "Прямая ссылка на .jar",
                new String[]{"https://…"}, null, v -> {
                    if (!v[0].startsWith("https://")) Ui.snack(getView(), "Нужна ссылка https://");
                    else act(() -> api.post("/files/pull", body("url", v[0], "directory", DIR)),
                            "Сервер скачивает файл, обновите список", true);
                }));
        Ui.text(content, "После изменений перезапустите сервер.", 13);
        for (JSONObject f : Ui.items(json)) {
            String name = Ui.str(f, "name");
            boolean off = name.endsWith(".jar.disabled");
            if (!f.optBoolean("is_file") || !(off || name.endsWith(".jar"))) continue;
            Ui.row(content, off ? R.drawable.ic_stop : R.drawable.ic_check_plugin, name,
                    (off ? "Отключён · " : "Включён · ") + Ui.size(f.optLong("size")), () -> menu(name, off));
        }
    }

    private void menu(String name, boolean off) {
        Ui.choose(requireContext(), name, new String[]{off ? "Включить" : "Отключить", "Удалить"}, i -> {
            if (i == 0) {
                String next = off ? name.substring(0, name.length() - ".disabled".length()) : name + ".disabled";
                act(() -> api.put("/files/rename", body("root", DIR,
                        "files", new JSONArray().put(body("from", name, "to", next)))), "Готово, перезапустите сервер", true);
            } else {
                Ui.confirm(requireContext(), SceneView.Scene.TRASH, "Удалить плагин?",
                        "Вы точно хотите удалить «" + name + "»? Файл нельзя будет восстановить.",
                        () -> act(() -> api.post("/files/delete", body("root", DIR, "files", new JSONArray().put(name))),
                                "Плагин удалён", true));
            }
        });
    }
}
