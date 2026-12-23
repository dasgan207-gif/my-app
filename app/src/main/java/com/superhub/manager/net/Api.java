package com.superhub.manager.net;

import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import com.superhub.manager.data.Prefs;
import com.superhub.manager.data.Server;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Pterodactyl Client API. Все методы блокирующие, вызывать через {@link #run}. */
public final class Api {
    private static final ExecutorService IO = Executors.newFixedThreadPool(4);
    private static final Handler UI = new Handler(Looper.getMainLooper());

    public interface Done<T> {
        void done(T result, Exception error);
    }

    public static <T> void run(Callable<T> task, Done<T> done) {
        IO.execute(() -> {
            T result = null;
            Exception error = null;
            try {
                result = task.call();
            } catch (Exception e) {
                error = e;
            }
            T r = result;
            Exception err = error;
            UI.post(() -> done.done(r, err));
        });
    }

    private final Server server;

    public Api(Server server) {
        this.server = server;
    }

    public static Api current() {
        return new Api(Prefs.server());
    }

    public Server server() {
        return server;
    }

    public static String enc(String s) {
        return Uri.encode(s);
    }

    /** Путь внутри /api/client/servers/{id}. */
    public JSONObject get(String path) throws Exception {
        return json("GET", base() + path, null);
    }

    public JSONObject post(String path, JSONObject body) throws Exception {
        return json("POST", base() + path, body);
    }

    public JSONObject put(String path, JSONObject body) throws Exception {
        return json("PUT", base() + path, body);
    }

    public void delete(String path) throws Exception {
        json("DELETE", base() + path, null);
    }

    /** Путь внутри /api/client. */
    public JSONObject client(String path) throws Exception {
        return json("GET", "/api/client" + path, null);
    }

    public String readFile(String file) throws Exception {
        return request("GET", base() + "/files/contents?file=" + enc(file), null, null);
    }

    public void writeFile(String file, String content) throws Exception {
        request("POST", base() + "/files/write?file=" + enc(file),
                content.getBytes(StandardCharsets.UTF_8), "text/plain");
    }

    private String base() {
        return "/api/client/servers/" + server.id;
    }

    private JSONObject json(String method, String path, JSONObject body) throws Exception {
        byte[] data = body == null ? null : body.toString().getBytes(StandardCharsets.UTF_8);
        String text = request(method, path, data, "application/json");
        try {
            return text.trim().isEmpty() ? new JSONObject() : new JSONObject(text);
        } catch (JSONException e) {
            throw new ApiException(0, "Панель вернула не JSON (возможно, защита от ботов или техработы)");
        }
    }

    private String request(String method, String path, byte[] body, String type) throws Exception {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(server.panel + path).openConnection();
            c.setRequestMethod(method);
            c.setConnectTimeout(12000);
            c.setReadTimeout(30000);
            // редиректы отключены, чтобы API-ключ не ушёл на чужой адрес
            c.setInstanceFollowRedirects(false);
            c.setRequestProperty("Authorization", "Bearer " + server.key);
            c.setRequestProperty("Accept", "application/json");
            c.setRequestProperty("User-Agent", "SuperhubManager/0.5 (Android)");
            if (body != null) {
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", type);
                try (OutputStream o = c.getOutputStream()) {
                    o.write(body);
                }
            }
            int code = c.getResponseCode();
            String text = read(code >= 400 ? c.getErrorStream() : c.getInputStream());
            if (code >= 300) throw new ApiException(code, message(code, text));
            return text;
        } catch (UnknownHostException e) {
            throw new ApiException(0, "Нет соединения: панель не найдена, проверьте интернет");
        } catch (SocketTimeoutException e) {
            throw new ApiException(0, "Панель не отвечает (тайм-аут)");
        } catch (IOException e) {
            throw new ApiException(0, "Ошибка сети: " + e.getMessage());
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private static String read(InputStream in) throws IOException {
        if (in == null) return "";
        try (InputStream stream = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = stream.read(buf)) > 0) {
                out.write(buf, 0, n);
                if (out.size() > 2_000_000) throw new IOException("слишком большой ответ (больше 2 МБ)");
            }
            return out.toString("UTF-8");
        }
    }

    private static String message(int code, String body) {
        String detail = "";
        try {
            JSONArray errors = new JSONObject(body).optJSONArray("errors");
            if (errors != null && errors.length() > 0) detail = errors.getJSONObject(0).optString("detail");
        } catch (JSONException ignored) {
        }
        String title;
        switch (code) {
            case 401: title = "Неверный или отозванный API-ключ"; break;
            case 403: title = "Нет доступа: у аккаунта нет этого разрешения"; break;
            case 404: title = "Не найдено: проверьте Server ID и панель"; break;
            case 409: title = "Сервер занят: устанавливается, переносится или заблокирован"; break;
            case 422: title = "Панель отклонила значение"; break;
            case 429: title = "Слишком много запросов, подождите минуту"; break;
            case 502:
            case 504: title = "Узел сервера недоступен"; break;
            default: title = "Ошибка панели " + code;
        }
        return detail.isEmpty() ? title : title + "\n" + detail;
    }
}
