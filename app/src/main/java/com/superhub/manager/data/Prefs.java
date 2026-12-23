package com.superhub.manager.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;

public final class Prefs {
    public static final String THEME = "theme";
    public static final String ANIM = "animations";
    public static final String SAVE_LOGS = "save_logs";
    public static final String DYNAMIC = "dynamic_colors";
    public static final String WELCOMED = "welcomed";
    public static final String PALETTE = "palette";
    public static final String HINTS = "hints";
    public static final String ANIM2 = "animations2";
    public static final String KEEP_HOURS = "keep_hours";
    public static final String SEEN = "seen_version";
    public static final String[] PANELS = {"https://panel.superhub.host", "https://free.superhub.host"};

    private static SharedPreferences sp;

    public static void init(Context c) {
        sp = c.getApplicationContext().getSharedPreferences("superhub", Context.MODE_PRIVATE);
    }

    public static boolean flag(String key, boolean def) {
        return sp.getBoolean(key, def);
    }

    public static void setFlag(String key, boolean value) {
        sp.edit().putBoolean(key, value).apply();
    }

    public static int number(String key, int def) {
        return sp.getInt(key, def);
    }

    public static void setNumber(String key, int value) {
        sp.edit().putInt(key, value).apply();
    }

    public static String shapeKey() {
        return "shape_" + current();
    }

    public static int theme() {
        return sp.getInt(THEME, 0);
    }

    public static void setTheme(int t) {
        sp.edit().putInt(THEME, t).apply();
        applyTheme();
    }

    public static void applyTheme() {
        int t = theme();
        AppCompatDelegate.setDefaultNightMode(t == 1 ? AppCompatDelegate.MODE_NIGHT_NO
                : t == 2 ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    private static JSONObject profiles() {
        try {
            return new JSONObject(sp.getString("profiles", "{}"));
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    private static String id(String nick) {
        return nick.trim().toLowerCase(Locale.ROOT);
    }

    private static String current() {
        return sp.getString("current", "");
    }

    private static JSONObject me() {
        JSONObject p = profiles().optJSONObject(current());
        return p == null ? new JSONObject() : p;
    }

    private static void put(String id, JSONObject profile) {
        try {
            sp.edit().putString("profiles", profiles().put(id, profile).toString()).apply();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    public static boolean loggedIn() {
        return profiles().has(current());
    }

    public static boolean exists(String nick) {
        return profiles().has(id(nick));
    }

    public static void register(String nick, String password, Server s) {
        try {
            String salt = Crypto.newSalt();
            put(id(nick), new JSONObject().put("nick", nick.trim()).put("salt", salt)
                    .put("hash", Crypto.hash(password, salt)).put("key", Crypto.encrypt(s.key))
                    .put("server", s.id).put("panel", s.panel));
            sp.edit().putString("current", id(nick)).apply();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean matches(JSONObject p, String password) {
        return p != null && Crypto.hash(password, p.optString("salt")).equals(p.optString("hash"));
    }

    public static boolean login(String nick, String password) {
        if (!matches(profiles().optJSONObject(id(nick)), password)) return false;
        sp.edit().putString("current", id(nick)).apply();
        return true;
    }

    public static boolean changePassword(String old, String next) {
        JSONObject p = me();
        if (!matches(p, old)) return false;
        try {
            String salt = Crypto.newSalt();
            put(current(), p.put("salt", salt).put("hash", Crypto.hash(next, salt)));
            return true;
        } catch (JSONException e) {
            return false;
        }
    }

    public static void logout() {
        sp.edit().remove("current").apply();
    }

    public static String nick() {
        return me().optString("nick");
    }

    public static Server server() {
        JSONObject p = me();
        return new Server(p.optString("panel", PANELS[0]), p.optString("server"), Crypto.decrypt(p.optString("key")));
    }

    public static void saveServer(Server s) {
        try {
            put(current(), me().put("key", Crypto.encrypt(s.key)).put("server", s.id).put("panel", s.panel));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }
}
