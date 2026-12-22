package com.superhub.manager.ui;

import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.superhub.manager.R;

import org.json.JSONObject;

import java.util.Locale;

public class ControlFragment extends Screen {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::poll;
    private TextView status, detail, name, cpu, ram, disk, error;
    private LinearProgressIndicator cpuBar, ramBar, diskBar;
    private JSONObject limits;
    private String lastState = "";
    private boolean polling;

    @Override
    protected void reload() {
        content.removeAllViews();
        name = Ui.title(content, "Сервер");

        LinearLayout hero = Ui.card(content);
        FrameLayout blob = new FrameLayout(requireContext());
        ImageView shape = new ImageView(requireContext());
        shape.setImageResource(R.drawable.blob);
        blob.addView(shape);
        status = new TextView(requireContext());
        status.setTextSize(30);
        status.setGravity(android.view.Gravity.CENTER);
        status.setText("…");
        blob.addView(status, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(requireContext(), 200), Ui.dp(requireContext(), 200));
        lp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        hero.addView(blob, lp);
        detail = Ui.text(hero, "", 14);
        detail.setGravity(android.view.Gravity.CENTER);

        LinearLayout stats = Ui.card(content);
        cpu = Ui.text(stats, "CPU", 18);
        cpuBar = bar(stats);
        ram = Ui.text(stats, "RAM", 18);
        ramBar = bar(stats);
        disk = Ui.text(stats, "Диск", 18);
        diskBar = bar(stats);

        error = Ui.text(content, "", 14);
        error.setTextColor(requireContext().getColor(R.color.error));
        error.setVisibility(View.GONE);

        LinearLayout first = pair();
        power(first, "Start", "start", R.drawable.ic_play_arrow, false);
        power(first, "Restart", "restart", R.drawable.ic_restart_alt, true);
        LinearLayout second = pair();
        power(second, "Stop", "stop", R.drawable.ic_stop, true);
        power(second, "Kill", "kill", R.drawable.ic_dangerous, true);
        Anim.stagger(content);

        limits = null;
        call(() -> api.get(""), (json, e) -> {
            if (json == null) return;
            JSONObject a = json.optJSONObject("attributes");
            if (a == null) return;
            name.setText(Ui.str(a, "name"));
            limits = a.optJSONObject("limits");
        });
    }

    private LinearProgressIndicator bar(LinearLayout parent) {
        LinearProgressIndicator b = new LinearProgressIndicator(requireContext());
        b.setTrackThickness(Ui.dp(requireContext(), 10));
        b.setTrackCornerRadius(Ui.dp(requireContext(), 5));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(requireContext(), 12);
        parent.addView(b, lp);
        return b;
    }

    private LinearLayout pair() {
        LinearLayout row = new LinearLayout(requireContext());
        content.addView(row, new LinearLayout.LayoutParams(-1, -2));
        return row;
    }

    private void power(LinearLayout row, String label, String signal, int icon, boolean confirm) {
        MaterialButton b = Ui.button(row, label, x -> {
            Runnable send = () -> act(() -> api.post("/power", body("signal", signal)),
                    "Сигнал " + label + " отправлен", false);
            if (confirm) Ui.confirm(requireContext(), label + "?", signal.equals("kill")
                    ? "Процесс будет убит без сохранения мира. Возможна потеря данных." : "Игроков отключит от сервера.", send);
            else send.run();
        });
        b.setIconResource(icon);
        b.setCornerRadius(Ui.dp(requireContext(), 24));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(requireContext(), 72), 1f);
        lp.setMargins(Ui.dp(requireContext(), 4), Ui.dp(requireContext(), 4), Ui.dp(requireContext(), 4), 0);
        b.setLayoutParams(lp);
    }

    @Override
    public void onResume() {
        super.onResume();
        polling = true;
        handler.post(tick);
    }

    @Override
    public void onPause() {
        polling = false;
        handler.removeCallbacks(tick);
        super.onPause();
    }

    /** Следующий запрос планируется после ответа, чтобы они не накапливались. */
    private void poll() {
        View view = getView();
        if (!polling || view == null) return;
        com.superhub.manager.net.Api.run(() -> api.get("/resources").getJSONObject("attributes"), (a, e) -> {
            if (!polling || getView() != view) return;
            if (e != null) showError(e);
            else render(a);
            handler.removeCallbacks(tick);
            handler.postDelayed(tick, 5000);
        });
    }

    private void showError(Exception e) {
        status.setText(Ui.isAccess(e) ? "Нет\nдоступа" : "Нет\nсвязи");
        if (error.getVisibility() != View.VISIBLE) {
            error.setVisibility(View.VISIBLE);
            Anim.shake(status);
        }
        error.setText(Ui.errorText(e));
    }

    private void render(JSONObject a) {
        error.setVisibility(View.GONE);
        String state = a.optString("current_state");
        JSONObject r = a.optJSONObject("resources");
        if (r == null) return;
        status.setText(state.equals("running") ? "Online" : state.equals("starting") ? "Запуск…"
                : state.equals("stopping") ? "Остановка…" : "Offline");
        status.setTextColor(requireContext().getColor(state.equals("running") ? R.color.online : R.color.on_card_variant));
        if (!state.equals(lastState)) Anim.pop(status);
        lastState = state;
        long up = r.optLong("uptime") / 1000;
        detail.setText(a.optBoolean("is_suspended") ? "Сервер заблокирован хостингом"
                : up > 0 ? String.format(Locale.US, "Аптайм %d ч %02d мин", up / 3600, up / 60 % 60) : "Сервер остановлен");

        double load = r.optDouble("cpu_absolute", 0);
        long mem = r.optLong("memory_bytes");
        long space = r.optLong("disk_bytes");
        long cpuMax = limits == null ? 0 : limits.optLong("cpu");
        long memMax = limits == null ? 0 : limits.optLong("memory") * 1048576;
        long diskMax = limits == null ? 0 : limits.optLong("disk") * 1048576;
        cpu.setText(String.format(Locale.US, "CPU  %.1f%%", load) + (cpuMax > 0 ? " из " + cpuMax + "%" : ""));
        ram.setText("RAM  " + Ui.size(mem) + (memMax > 0 ? " из " + Ui.size(memMax) : ""));
        disk.setText("Диск  " + Ui.size(space) + (diskMax > 0 ? " из " + Ui.size(diskMax) : ""));
        progress(cpuBar, load, cpuMax > 0 ? cpuMax : 100);
        progress(ramBar, mem, memMax);
        progress(diskBar, space, diskMax);
    }

    private static void progress(LinearProgressIndicator bar, double value, double max) {
        bar.setProgressCompat(max > 0 ? (int) Math.min(100, value * 100 / max) : 0, Anim.on());
    }
}
