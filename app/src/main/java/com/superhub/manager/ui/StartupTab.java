package com.superhub.manager.ui;

import com.superhub.manager.R;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class StartupTab extends Screen {
    @Override
    protected void reload() {
        load(() -> api.get("/startup"), this::render);
    }

    private void render(JSONObject json) {
        JSONObject meta = json.optJSONObject("meta");
        JSONObject images = meta == null ? null : meta.optJSONObject("docker_images");
        if (images != null && images.length() > 0) {
            Ui.header(content, "Версия Java (Docker-образ)");
            Ui.row(content, R.drawable.ic_tune, "Выбрать версию Java", "Применится после перезапуска", () -> {
                List<String> labels = new ArrayList<>();
                for (Iterator<String> i = images.keys(); i.hasNext(); ) labels.add(i.next());
                Ui.choose(requireContext(), "Версия Java", labels.toArray(new String[0]),
                        i -> act(() -> api.put("/settings/docker-image",
                                body("docker_image", images.optString(labels.get(i)))), "Образ изменён", true));
            });
        }
        if (meta != null) {
            Ui.header(content, "Команда запуска");
            Ui.text(Ui.card(content), Ui.str(meta, "startup_command"), 12).setTextIsSelectable(true);
        }
        Ui.header(content, "Переменные: версия, ядро и другие");
        for (JSONObject v : Ui.items(json)) {
            String value = v.isNull("server_value") ? Ui.str(v, "default_value") : Ui.str(v, "server_value");
            boolean editable = v.optBoolean("is_editable");
            Ui.row(content, editable ? R.drawable.ic_tune : R.drawable.ic_lock, Ui.str(v, "name"),
                    value.isEmpty() ? "(пусто)" : value, () -> {
                        if (!editable) {
                            Ui.snack(getView(), "Эта переменная доступна только для чтения");
                            return;
                        }
                        Ui.form(requireContext(), Ui.str(v, "name"),
                                new String[]{Ui.str(v, "env_variable")}, new String[]{value},
                                x -> act(() -> api.put("/startup/variable",
                                        body("key", Ui.str(v, "env_variable"), "value", x[0])), "Сохранено", true));
                    });
        }
    }
}
