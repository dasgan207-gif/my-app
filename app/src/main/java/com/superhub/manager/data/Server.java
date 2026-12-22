package com.superhub.manager.data;

/** Параметры подключения к серверу. */
public final class Server {
    public final String panel;
    public final String id;
    public final String key;

    public Server(String panel, String id, String key) {
        this.panel = panel;
        this.id = id;
        this.key = key;
    }

    /** null, если всё заполнено верно, иначе текст ошибки. */
    public String validate() {
        if (!key.startsWith("ptlc_") || key.length() < 20 || !key.matches("[A-Za-z0-9_]+")) {
            return "API-ключ должен начинаться с ptlc_ (Account → API Credentials)";
        }
        if (!id.matches("[A-Za-z0-9-]{8,36}")) return "Server ID: 8 символов из адреса сервера в панели";
        return null;
    }
}
