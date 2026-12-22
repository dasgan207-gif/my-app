package com.superhub.manager.ui;

import com.superhub.manager.R;

import org.json.JSONObject;

public class NetworkTab extends Screen {
    @Override
    protected void reload() {
        load(() -> api.get("/network/allocations"), this::render);
    }

    private void render(JSONObject json) {
        Ui.button(content, "Добавить порт",
                b -> act(() -> api.post("/network/allocations", null), "Порт добавлен", true));
        for (JSONObject x : Ui.items(json)) {
            String host = Ui.str(x, "ip_alias").isEmpty() ? Ui.str(x, "ip") : Ui.str(x, "ip_alias");
            String address = host + ":" + x.optInt("port");
            boolean main = x.optBoolean("is_default");
            Ui.row(content, R.drawable.ic_lan, address,
                    (main ? "Основной" : "Дополнительный") + (Ui.str(x, "notes").isEmpty() ? "" : " · " + Ui.str(x, "notes")),
                    () -> menu(x, address, main));
        }
    }

    private void menu(JSONObject x, String address, boolean main) {
        String path = "/network/allocations/" + x.optInt("id");
        String[] actions = main ? new String[]{"Копировать", "Заметка"}
                : new String[]{"Копировать", "Заметка", "Сделать основным", "Удалить"};
        Ui.choose(requireContext(), address, actions, i -> {
            if (i == 0) Ui.copy(getView(), address);
            else if (i == 1) Ui.form(requireContext(), "Заметка", new String[]{"Текст"}, new String[]{Ui.str(x, "notes")},
                    v -> act(() -> api.post(path, body("notes", v[0])), "Сохранено", true));
            else if (i == 2) act(() -> api.post(path + "/primary", null), "Основной порт изменён", true);
            else Ui.confirm(requireContext(), SceneView.Scene.TRASH, "Удалить порт?", address, () -> act(() -> {
                api.delete(path);
                return null;
            }, "Порт удалён", true));
        });
    }
}
