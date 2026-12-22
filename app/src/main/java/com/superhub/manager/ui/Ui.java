package com.superhub.manager.ui;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;
import com.superhub.manager.R;
import com.superhub.manager.net.ApiException;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Маленький набор строительных блоков в стиле Pixel. */
final class Ui {
    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    private static <T extends View> T inflate(ViewGroup parent, int layout) {
        @SuppressWarnings("unchecked")
        T v = (T) LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        parent.addView(v);
        return v;
    }

    static LinearLayout card(ViewGroup parent) {
        View card = inflate(parent, R.layout.item_card);
        return card.findViewById(R.id.body);
    }

    static TextView text(ViewGroup parent, CharSequence s, int sp) {
        TextView t = new TextView(parent.getContext());
        t.setText(s);
        t.setTextSize(sp);
        t.setPadding(0, dp(parent.getContext(), 2), 0, dp(parent.getContext(), 2));
        parent.addView(t);
        return t;
    }

    static TextView title(ViewGroup parent, String s) {
        TextView t = text(parent, s, 32);
        t.setPadding(dp(parent.getContext(), 8), dp(parent.getContext(), 24), 0, dp(parent.getContext(), 8));
        return t;
    }

    static TextView header(ViewGroup parent, String s) {
        TextView t = text(parent, s, 14);
        t.setPadding(dp(parent.getContext(), 8), dp(parent.getContext(), 20), 0, 0);
        return t;
    }

    static View row(ViewGroup parent, int icon, String title, String subtitle, Runnable click) {
        View v = inflate(parent, R.layout.item_row);
        ((ImageView) v.findViewById(R.id.icon)).setImageResource(icon);
        ((TextView) v.findViewById(R.id.title)).setText(title);
        TextView sub = v.findViewById(R.id.subtitle);
        sub.setText(subtitle);
        if (subtitle == null || subtitle.isEmpty()) sub.setVisibility(View.GONE);
        if (click != null) {
            v.setOnClickListener(x -> click.run());
            Anim.press(v);
        }
        return v;
    }

    static TextInputLayout input(ViewGroup parent, String hint, String value) {
        TextInputLayout til = inflate(parent, R.layout.item_input);
        til.setHint(hint);
        if (value != null) til.getEditText().setText(value);
        til.getEditText().setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        return til;
    }

    static TextInputLayout secret(ViewGroup parent, String hint, String value) {
        TextInputLayout til = input(parent, hint, value);
        til.getEditText().setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        til.setEndIconMode(TextInputLayout.END_ICON_PASSWORD_TOGGLE);
        return til;
    }

    static String value(TextInputLayout til) {
        return til.getEditText().getText().toString().trim();
    }

    static void fail(TextInputLayout til, String message) {
        til.setError(message);
        Anim.shake(til);
    }

    static MaterialButton button(ViewGroup parent, String label, Consumer<MaterialButton> click) {
        return setup(inflate(parent, R.layout.item_button), label, click);
    }

    static MaterialButton outlined(ViewGroup parent, String label, Consumer<MaterialButton> click) {
        return setup(inflate(parent, R.layout.item_button_outlined), label, click);
    }

    private static MaterialButton setup(MaterialButton b, String label, Consumer<MaterialButton> click) {
        b.setText(label);
        b.setOnClickListener(v -> click.accept(b));
        Anim.press(b);
        return b;
    }

    static MaterialSwitch toggle(ViewGroup parent, String label, boolean checked, Consumer<Boolean> change) {
        MaterialSwitch s = inflate(parent, R.layout.item_switch);
        s.setText(label);
        s.setChecked(checked);
        s.setOnCheckedChangeListener((b, value) -> change.accept(value));
        return s;
    }

    static void snack(View anchor, String message) {
        if (anchor == null) return;
        Snackbar s = Snackbar.make(anchor, message, Snackbar.LENGTH_LONG);
        TextView t = s.getView().findViewById(com.google.android.material.R.id.snackbar_text);
        t.setMaxLines(5);
        s.show();
    }

    static void copy(View anchor, String text) {
        ClipboardManager cm = (ClipboardManager) anchor.getContext().getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("superhub", text));
        snack(anchor, "Скопировано");
    }

    static void confirm(Context c, SceneView.Scene scene, String title, String message, Runnable ok) {
        LinearLayout box = box(c);
        box.addView(new SceneView(c, scene), new LinearLayout.LayoutParams(-1, dp(c, 150)));
        text(box, message, 15).setGravity(Gravity.CENTER);
        ScrollView scroll = new ScrollView(c);
        scroll.addView(box);
        new MaterialAlertDialogBuilder(c).setTitle(title).setView(scroll)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Да", (d, w) -> ok.run()).show();
    }

    static void choose(Context c, String title, String[] items, Consumer<Integer> picked) {
        new MaterialAlertDialogBuilder(c).setTitle(title)
                .setItems(items, (d, which) -> picked.accept(which)).show();
    }

    static LinearLayout box(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(c, 24), dp(c, 8), dp(c, 24), dp(c, 8));
        return l;
    }

    /** Диалог с полями ввода; hints и values одной длины. */
    static void form(Context c, String title, String[] hints, String[] values, Consumer<String[]> ok) {
        LinearLayout box = box(c);
        TextInputLayout[] fields = new TextInputLayout[hints.length];
        for (int i = 0; i < hints.length; i++) fields[i] = input(box, hints[i], values == null ? "" : values[i]);
        ScrollView scroll = new ScrollView(c);
        scroll.addView(box);
        new MaterialAlertDialogBuilder(c).setTitle(title).setView(scroll)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", (d, w) -> {
                    String[] out = new String[fields.length];
                    for (int i = 0; i < fields.length; i++) out[i] = value(fields[i]);
                    ok.accept(out);
                }).show();
    }

    static int errorIcon(Exception e) {
        if (e instanceof ApiException) {
            ApiException a = (ApiException) e;
            if (a.isAccess()) return R.drawable.ic_lock;
            if (a.code == 0 || a.code >= 500) return R.drawable.ic_cloud_off;
        }
        return R.drawable.ic_error;
    }

    static boolean isAccess(Exception e) {
        return e instanceof ApiException && ((ApiException) e).isAccess();
    }

    static String errorText(Exception e) {
        return e.getMessage() == null ? "Неизвестная ошибка" : e.getMessage();
    }

    /** Крупная иконка с анимацией: замок при отказе в доступе, облако при обрыве связи. */
    static LinearLayout errorBlock(ViewGroup parent, Exception e) {
        Context c = parent.getContext();
        LinearLayout l = box(c);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView icon = new ImageView(c);
        icon.setImageResource(errorIcon(e));
        icon.setBackgroundResource(R.drawable.circle);
        icon.setColorFilter(c.getColor(R.color.error));
        int pad = dp(c, 20);
        icon.setPadding(pad, pad, pad, pad);
        l.addView(icon, new LinearLayout.LayoutParams(dp(c, 88), dp(c, 88)));
        TextView h = text(l, isAccess(e) ? "Доступ запрещён" : "Что-то пошло не так", 22);
        h.setGravity(Gravity.CENTER);
        text(l, errorText(e), 14).setGravity(Gravity.CENTER);
        parent.addView(l, new ViewGroup.LayoutParams(-1, -2));
        Anim.pop(icon);
        icon.postDelayed(() -> Anim.shake(icon), 330);
        return l;
    }

    /** Ошибка действия: отказ в доступе показываем окном, остальное снизу. */
    static void error(Activity a, View anchor, Exception e) {
        if (a == null || a.isFinishing()) return;
        if (isAccess(e)) {
            LinearLayout box = box(a);
            errorBlock(box, e);
            AlertDialog d = new MaterialAlertDialogBuilder(a).setView(box).setPositiveButton("Понятно", null).create();
            d.show();
        } else {
            snack(anchor, errorText(e));
            if (anchor != null) Anim.shake(anchor);
        }
    }

    /** attributes всех элементов списка Pterodactyl. */
    static List<JSONObject> items(JSONObject response) {
        List<JSONObject> out = new ArrayList<>();
        JSONArray data = response == null ? null : response.optJSONArray("data");
        for (int i = 0; data != null && i < data.length(); i++) {
            JSONObject o = data.optJSONObject(i);
            if (o != null) out.add(o.optJSONObject("attributes") == null ? o : o.optJSONObject("attributes"));
        }
        return out;
    }

    static String str(JSONObject o, String key) {
        return o == null || o.isNull(key) ? "" : o.optString(key);
    }

    static String size(long bytes) {
        if (bytes < 1024) return bytes + " Б";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f КБ", bytes / 1024.0);
        if (bytes < 1024L * 1024 * 1024) return String.format(Locale.US, "%.0f МБ", bytes / 1048576.0);
        return String.format(Locale.US, "%.2f ГБ", bytes / 1073741824.0);
    }
}
