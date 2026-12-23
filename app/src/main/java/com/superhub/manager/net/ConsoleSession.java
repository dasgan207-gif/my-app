package com.superhub.manager.net;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.superhub.manager.data.LogStore;
import com.superhub.manager.data.Prefs;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.net.URI;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** WebSocket-консоль. Работает, пока открыт главный экран. Поля меняются только в UI-потоке. */
public final class ConsoleSession {
    public interface Listener {
        void onLine(String line);

        void onState(String state);
    }

    private static final int BUFFER = 600;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ArrayDeque<String> lines = new ArrayDeque<>();
    /** Строки, уже лежащие в файле: не пишем их повторно при запросе истории. */
    private final Map<String, Integer> known = new HashMap<>();
    private final Api api;
    private final LogStore store;
    private WebSocketClient socket;
    private Listener listener;
    private String state = "Отключено";
    private boolean active;
    private int generation;
    private int attempt;
    private long historyUntil;
    /** Что было на экране до запроса истории: не показываем это второй раз. */
    private final Map<String, Integer> shown = new HashMap<>();
    private JSONObject stats;
    private long statsAt;

    public ConsoleSession(Context c, Api api) {
        this.api = api;
        this.store = new LogStore(c, api.server());
    }

    public void setListener(Listener l) {
        listener = l;
        if (l != null) l.onState(state);
    }

    /** Свежие CPU/RAM из WebSocket или null, если им больше трёх секунд. */
    public JSONObject stats() {
        return System.currentTimeMillis() - statsAt < 3000 ? stats : null;
    }

    public List<String> lines() {
        return new ArrayList<>(lines);
    }

    public LogStore store() {
        return store;
    }

    public void start() {
        if (active) return;
        active = true;
        connect();
    }

    public void stop() {
        active = false;
        generation++;
        ui.removeCallbacksAndMessages(null);
        if (socket != null) socket.close();
        socket = null;
        setState("Отключено");
    }

    private void connect() {
        int gen = ++generation;
        setState("Подключение…");
        Api.run(() -> api.get("/websocket").getJSONObject("data"), (data, error) -> {
            if (gen != generation) return;
            if (error != null) {
                setState(error.getMessage());
                // при ошибке доступа повторять бессмысленно
                if (!(error instanceof ApiException && ((ApiException) error).isAccess())) retry();
                return;
            }
            open(gen, data.optString("socket"), data.optString("token"));
        });
    }

    private void open(int gen, String url, String token) {
        if (!url.startsWith("wss://")) {
            setState("Узел не поддерживает защищённое соединение (wss)");
            return;
        }
        Map<String, String> headers = new HashMap<>();
        headers.put("Origin", api.server().panel);
        socket = new WebSocketClient(URI.create(url), headers) {
            @Override
            public void onOpen(ServerHandshake h) {
                send(event("auth", token));
            }

            @Override
            public void onMessage(String message) {
                ui.post(() -> handle(gen, message));
            }

            @Override
            public void onClose(int code, String reason, boolean remote) {
                ui.post(() -> {
                    if (gen != generation) return;
                    setState("Соединение потеряно");
                    retry();
                });
            }

            @Override
            public void onError(Exception ex) {
                ui.post(() -> {
                    if (gen == generation) setState("Ошибка WebSocket: " + ex.getMessage());
                });
            }
        };
        socket.setConnectionLostTimeout(30);
        socket.connect();
    }

    private void retry() {
        if (!active) return;
        int gen = generation;
        long delay = Math.min(30000, 2000L << Math.min(attempt++, 4));
        ui.postDelayed(() -> {
            if (active && gen == generation) connect();
        }, delay);
    }

    private void handle(int gen, String message) {
        if (gen != generation || socket == null) return;
        try {
            JSONObject o = new JSONObject(message);
            JSONArray args = o.optJSONArray("args");
            String arg = args == null ? "" : args.optString(0);
            switch (o.optString("event")) {
                case "auth success":
                    attempt = 0;
                    setState("Подключено");
                    rememberSaved();
                    shown.clear();
                    for (String l : lines) shown.merge(l, 1, Integer::sum);
                    historyUntil = System.currentTimeMillis() + 3000;
                    send("send logs", null);
                    break;
                case "console output":
                case "install output":
                case "daemon message":
                    add(arg);
                    break;
                case "stats":
                    stats = new JSONObject(arg);
                    statsAt = System.currentTimeMillis();
                    break;
                case "status":
                    setState("Подключено · " + arg);
                    break;
                case "token expiring":
                    refreshToken(gen);
                    break;
                case "token expired":
                case "jwt error":
                    socket.close();
                    break;
                default:
            }
        } catch (JSONException ignored) {
        }
    }

    private void refreshToken(int gen) {
        Api.run(() -> api.get("/websocket").getJSONObject("data").getString("token"), (token, error) -> {
            if (gen == generation && error == null) send("auth", token);
        });
    }

    private void rememberSaved() {
        known.clear();
        for (String saved : store.read(BUFFER)) {
            String text = saved.substring(saved.indexOf('\t') + 1);
            known.merge(text, 1, Integer::sum);
        }
    }

    private void add(String raw) {
        String line = raw.replaceAll("\u001B\\[[0-9;?]*[A-Za-ln-z]", "").replace("\r", "");
        boolean saved = false;
        if (System.currentTimeMillis() < historyUntil) {
            saved = take(known, line);
            if (take(shown, line)) return;
        }
        if (!saved && Prefs.flag(Prefs.SAVE_LOGS, true)) store.append(line);
        lines.add(line);
        if (lines.size() > BUFFER) lines.poll();
        if (listener != null) listener.onLine(line);
    }

    private static boolean take(Map<String, Integer> from, String line) {
        Integer n = from.get(line);
        if (n == null || n <= 0) return false;
        from.put(line, n - 1);
        return true;
    }

    /** Отправленная команда тоже видна в консоли и в журнале. */
    public void echo(String command) {
        historyUntil = 0;
        add("> " + command);
    }

    private void send(String event, String arg) {
        if (socket != null && socket.isOpen()) socket.send(event(event, arg));
    }

    private static String event(String name, String arg) {
        try {
            return new JSONObject().put("event", name)
                    .put("args", new JSONArray().put(arg == null ? JSONObject.NULL : arg)).toString();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    private void setState(String s) {
        state = s;
        if (listener != null) listener.onState(s);
    }
}
