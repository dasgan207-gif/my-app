package com.superhub.manager.net;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Загрузка файла по одноразовой ссылке панели (GET /files/upload). Ключ API на узел не отправляется. */
public final class Upload {
    public static void send(Context c, Api api, Uri file, String directory) throws Exception {
        String url = api.get("/files/upload").getJSONObject("attributes").getString("url");
        if (!url.startsWith("https://")) throw new ApiException(0, "Узел не поддерживает безопасную загрузку");
        url += "&directory=" + Api.enc(directory);
        String name = name(c, file);
        String boundary = "superhub" + System.nanoTime();
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        try (InputStream in = c.getContentResolver().openInputStream(file)) {
            if (in == null) throw new IOException("файл не открылся");
            h.setRequestMethod("POST");
            h.setDoOutput(true);
            h.setInstanceFollowRedirects(false);
            h.setConnectTimeout(15000);
            h.setReadTimeout(60000);
            h.setChunkedStreamingMode(32 * 1024);
            h.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
            try (OutputStream out = h.getOutputStream()) {
                write(out, "--" + boundary + "\r\nContent-Disposition: form-data; name=\"files\"; filename=\"" + name
                        + "\"\r\nContent-Type: application/octet-stream\r\n\r\n");
                byte[] buffer = new byte[32 * 1024];
                int n;
                while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
                write(out, "\r\n--" + boundary + "--\r\n");
            }
            int code = h.getResponseCode();
            if (code >= 300) {
                throw new ApiException(code, code == 413 ? "Файл больше лимита панели"
                        : "Не удалось загрузить " + name + " (ошибка " + code + ")");
            }
        } catch (IOException e) {
            throw new ApiException(0, "Ошибка загрузки " + name + ": " + e.getMessage());
        } finally {
            h.disconnect();
        }
    }

    private static String name(Context c, Uri uri) {
        String name = null;
        try (Cursor q = c.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (q != null && q.moveToFirst()) name = q.getString(0);
        }
        if (name == null) name = "file.bin";
        return name.replaceAll("[\\r\\n\"/\\\\]", "_");
    }

    private static void write(OutputStream out, String s) throws IOException {
        out.write(s.getBytes(StandardCharsets.UTF_8));
    }
}
