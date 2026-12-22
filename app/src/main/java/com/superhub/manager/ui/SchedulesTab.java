package com.superhub.manager.ui;

import com.superhub.manager.R;

import org.json.JSONObject;

import java.util.List;

public class SchedulesTab extends Screen {
    private static final String[] FIELDS = {"Название", "Минуты (cron)", "Часы", "День месяца", "Месяц", "День недели"};
    private static final String[] KEYS = {"minute", "hour", "day_of_month", "month", "day_of_week"};

    @Override
    protected void reload() {
        load(() -> api.get("/schedules"), this::render);
    }

    private void render(JSONObject json) {
        Ui.button(content, "Новое расписание", b -> Ui.form(requireContext(), "Расписание", FIELDS,
                new String[]{"", "0", "4", "*", "*", "*"},
                v -> act(() -> api.post("/schedules", schedule(v, true, false)), "Создано, добавьте задачу", true)));
        for (JSONObject x : Ui.items(json)) {
            JSONObject cron = x.optJSONObject("cron");
            StringBuilder time = new StringBuilder();
            for (String k : KEYS) time.append(Ui.str(cron, k)).append(' ');
            Ui.row(content, R.drawable.ic_schedule, Ui.str(x, "name"),
                    (x.optBoolean("is_active") ? "Включено" : "Выключено") + " · " + time.toString().trim()
                            + " · задач: " + tasks(x).size(), () -> menu(x));
        }
    }

    private static List<JSONObject> tasks(JSONObject schedule) {
        JSONObject rel = schedule.optJSONObject("relationships");
        return Ui.items(rel == null ? null : rel.optJSONObject("tasks"));
    }

    private static JSONObject schedule(String[] v, boolean active, boolean onlyOnline) {
        return body("name", v[0], "minute", v[1], "hour", v[2], "day_of_month", v[3], "month", v[4],
                "day_of_week", v[5], "is_active", active, "only_when_online", onlyOnline);
    }

    private void menu(JSONObject x) {
        String path = "/schedules/" + x.optInt("id");
        boolean active = x.optBoolean("is_active");
        String[] values = new String[6];
        values[0] = Ui.str(x, "name");
        for (int i = 0; i < KEYS.length; i++) values[i + 1] = Ui.str(x.optJSONObject("cron"), KEYS[i]);
        String[] actions = {"Запустить сейчас", active ? "Выключить" : "Включить", "Изменить",
                "Добавить задачу", "Удалить задачу", "Удалить расписание"};
        Ui.choose(requireContext(), values[0], actions, i -> {
            boolean online = x.optBoolean("only_when_online");
            if (i == 0) act(() -> api.post(path + "/execute", null), "Запущено", false);
            else if (i == 1) act(() -> api.post(path, schedule(values, !active, online)), "Сохранено", true);
            else if (i == 2) Ui.form(requireContext(), "Расписание", FIELDS, values,
                    v -> act(() -> api.post(path, schedule(v, active, online)), "Сохранено", true));
            else if (i == 3) addTask(path);
            else if (i == 4) removeTask(path, tasks(x));
            else Ui.confirm(requireContext(), SceneView.Scene.TRASH, "Удалить расписание?", values[0], () -> act(() -> {
                api.delete(path);
                return null;
            }, "Удалено", true));
        });
    }

    private void addTask(String path) {
        Ui.choose(requireContext(), "Действие", new String[]{"Команда", "Питание", "Бэкап"}, i -> {
            String action = i == 0 ? "command" : i == 1 ? "power" : "backup";
            String hint = i == 0 ? "Команда без /" : i == 1 ? "start / restart / stop / kill" : "Исключить файлы (необязательно)";
            Ui.form(requireContext(), "Задача", new String[]{hint, "Задержка, секунд (0–900)"},
                    new String[]{i == 1 ? "restart" : "", "0"}, v -> {
                        int offset;
                        try {
                            offset = Integer.parseInt(v[1]);
                        } catch (NumberFormatException e) {
                            Ui.snack(getView(), "Задержка должна быть числом");
                            return;
                        }
                        act(() -> api.post(path + "/tasks",
                                body("action", action, "payload", v[0], "time_offset", offset)), "Задача добавлена", true);
                    });
        });
    }

    private void removeTask(String path, List<JSONObject> tasks) {
        if (tasks.isEmpty()) {
            Ui.snack(getView(), "Задач нет");
            return;
        }
        String[] names = new String[tasks.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = Ui.str(tasks.get(i), "action") + ": " + Ui.str(tasks.get(i), "payload");
        }
        Ui.choose(requireContext(), "Удалить задачу", names, i -> act(() -> {
            api.delete(path + "/tasks/" + tasks.get(i).optInt("id"));
            return null;
        }, "Задача удалена", true));
    }
}
