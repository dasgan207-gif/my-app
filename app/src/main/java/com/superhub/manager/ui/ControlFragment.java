package com.superhub.manager.ui;

import android.os.Handler;
import android.os.Looper;
import android.view.View;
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
    private StatusView status;
    private TextView statusText, detail, name, cpu, ram, disk, error;
    private LinearProgressIndicator cpuBar, ramBar, diskBar;
    private JSONObject limits;
    private String lastState = "";
    private boolean polling;
    private boolean suspended;
    private boolean loadingInfo;
    private long lastRest;
    private int ticks;
    private com.airbnb.lottie.LottieAnimationView emoji;
    private String emojiName = "";
    private final com.google.android.material.button.MaterialButton[] power = new com.google.android.material.button.MaterialButton[4];
    private long lockedUntil;

    @Override
    protected void reload() {
        content.removeAllViews();
        name = Ui.title(content, "Сервер");

        LinearLayout hero = Ui.card(content);
        status = new StatusView(requireContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(requireContext(), 200), Ui.dp(requireContext(), 200));
        lp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        android.widget.FrameLayout stage = new android.widget.FrameLayout(requireContext());
        stage.addView(status, new android.widget.FrameLayout.LayoutParams(-1, -1));
        emoji = null;
        emojiName = "";
        if (Anim2.on()) {
            status.hideIcon = true;
            emoji = new com.airbnb.lottie.LottieAnimationView(requireContext());
            android.widget.FrameLayout.LayoutParams center = new android.widget.FrameLayout.LayoutParams(
                    Ui.dp(requireContext(), 100), Ui.dp(requireContext(), 100), android.view.Gravity.CENTER);
            stage.addView(emoji, center);
        }
        hero.addView(stage, lp);
        statusText = Ui.text(hero, "Загрузка…", 24);
        statusText.setGravity(android.view.Gravity.CENTER);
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
        loadingInfo = false;
        info();
    }

    /** Название и лимиты; при неудаче повторяется вместе с опросом. */
    private void info() {
        View view = getView();
        if (loadingInfo || view == null) return;
        loadingInfo = true;
        com.superhub.manager.net.Api.run(() -> api.get("").getJSONObject("attributes"), (a, e) -> {
            if (getView() != view) return;
            loadingInfo = false;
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

    private void emoji(String name) {
        if (emoji == null || name.equals(emojiName)) return;
        emojiName = name;
        Anim2.play(emoji, name);
    }

    /** Доступны только те действия, которые имеют смысл в текущем состоянии. */
    private void enable(String state) {
        if (android.os.SystemClock.uptimeMillis() < lockedUntil) return;
        boolean offline = state.equals("offline"), running = state.equals("running"), stopping = state.equals("stopping");
        boolean[] on = {offline, running, running || state.equals("starting"), !offline || stopping};
        for (int i = 0; i < power.length; i++) {
            power[i].setEnabled(on[i] && !suspended);
            power[i].setAlpha(on[i] && !suspended ? 1f : 0.45f);
        }
    }

    private void power(LinearLayout row, String label, String signal, int icon, boolean confirm) {
        MaterialButton b = Ui.button(row, label, x -> {
            Runnable send = () -> {
                // защита от повторных нажатий
                lockedUntil = android.os.SystemClock.uptimeMillis() + 2500;
                for (com.google.android.material.button.MaterialButton other : power) other.setEnabled(false);
                act(() -> api.post("/power", body("signal", signal)), "Сигнал " + label + " отправлен", false);
            };
            if (confirm) Ui.confirm(requireContext(), signal.equals("kill") ? SceneView.Scene.KILL
                    : signal.equals("restart") ? SceneView.Scene.RESTART : SceneView.Scene.STOP, label + "?", signal.equals("kill")
                    ? "Процесс будет убит без сохранения мира. Возможна потеря данных." : "Игроков отключит от сервера.", send);
            else send.run();
        });
        b.setIconResource(icon);
        power[signal.equals("start") ? 0 : signal.equals("restart") ? 1 : signal.equals("stop") ? 2 : 3] = b;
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

    /** Каждую секунду берём данные из WebSocket; если их нет, спрашиваем панель раз в 2 секунды. */
    private void poll() {
        View view = getView();
        if (!polling || view == null) return;
        if (limits == null && ticks % 5 == 4) info();
        ticks++;
        JSONObject live = ((MainActivity) requireActivity()).console().stats();
        long now = android.os.SystemClock.uptimeMillis();
        // раз в 10 секунд всё равно спрашиваем панель: только она сообщает о блокировке
        if (live != null) render(live.optString("state"), live, live.optLong("uptime"));
        if (now - lastRest >= (live == null ? 2000 : 10000)) {
            lastRest = now;
            com.superhub.manager.net.Api.run(() -> api.get("/resources").getJSONObject("attributes"), (a, e) -> {
                if (!polling || getView() != view) return;
                if (e != null) {
                    if (((MainActivity) requireActivity()).console().stats() == null) showError(e);
                    return;
                }
                suspended = a.optBoolean("is_suspended");
                JSONObject r = a.optJSONObject("resources");
                if (r != null && ((MainActivity) requireActivity()).console().stats() == null) {
                    render(a.optString("current_state"), r, r.optLong("uptime"));
                }
            });
        }
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, 1000);
    }

    private void showError(Exception e) {
        status.setState(Ui.isAccess(e) ? StatusView.DENIED : StatusView.NO_LINK);
        statusText.setText(Ui.isAccess(e) ? "Нет доступа" : "Нет связи");
        emoji(Ui.isAccess(e) ? "lock" : "plug");
        if (error.getVisibility() != View.VISIBLE) {
            error.setVisibility(View.VISIBLE);
            Anim.shake(status);
        }
        error.setText(Ui.errorText(e));
    }

    private void render(String state, JSONObject r, long uptime) {
        error.setVisibility(View.GONE);
        status.setState(state.equals("running") ? StatusView.ONLINE : state.equals("starting") ? StatusView.STARTING
                : state.equals("stopping") ? StatusView.STOPPING : StatusView.OFFLINE);
        statusText.setText(state.equals("running") ? "Online" : state.equals("starting") ? "Запуск…"
                : state.equals("stopping") ? "Остановка…" : "Offline");
        emoji(state.equals("running") ? "check" : state.equals("starting") ? "rocket"
                : state.equals("stopping") ? "hourglass" : "sleep");
        enable(state);
        if (!state.equals(lastState)) Anim.pop(statusText);
        lastState = state;
        long up = uptime / 1000;
        detail.setText(suspended ? "Сервер заблокирован хостингом"
                : state.equals("starting") ? "Сервер запускается, подождите"
                : state.equals("stopping") ? "Сервер выключается" : up > 0
                ? String.format(Locale.US, "Аптайм %d ч %02d мин %02d с", up / 3600, up / 60 % 60, up % 60)
                : "Сервер остановлен");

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
