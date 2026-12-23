package com.superhub.manager.ui;

import com.superhub.manager.R;

import org.json.JSONObject;

public class ActivityTab extends Screen {
    @Override
    protected void reload() {
        load(() -> api.get("/activity?sort=-timestamp&per_page=50"), this::render);
    }

    private void render(JSONObject json) {
        Ui.outlined(content, "Обновить", b -> reload());
        if (Ui.items(json).isEmpty()) Ui.header(content, "Записей пока нет");
        for (JSONObject x : Ui.items(json)) {
            Ui.row(content, R.drawable.ic_history, Ui.str(x, "event"),
                    Ui.str(x, "timestamp").replace('T', ' ') + "  " + Ui.str(x, "ip"), null);
        }
    }
}
