package com.superhub.manager.ui;

import android.app.Activity;
import android.content.Context;
import android.util.TypedValue;

import com.superhub.manager.R;
import com.superhub.manager.data.Prefs;

/** Цветовые темы приложения. */
final class Palette {
    static final String[] NAMES = {"Лайм", "Жёлтая", "Красная", "Закат", "Океан", "Лаванда", "Сакура", "Мята", "Графит"};
    private static final int[] STYLES = {0, R.style.Overlay_Yellow, R.style.Overlay_Red, R.style.Overlay_Sunset,
            R.style.Overlay_Ocean, R.style.Overlay_Lavender, R.style.Overlay_Sakura, R.style.Overlay_Mint,
            R.style.Overlay_Graphite};
    static final int[] SWATCH = {0xFF4C6610, 0xFFC79F00, 0xFFB3261E, 0xFFDB4A04, 0xFF10649D, 0xFF5B36A8,
            0xFFA61D57, 0xFF1D8A67, 0xFF4B515A};
    private static final int SUNSET = 3;

    static int index() {
        int i = Prefs.number(Prefs.PALETTE, 0);
        return i >= 0 && i < NAMES.length ? i : 0;
    }

    static String stamp() {
        return index() + ":" + Prefs.flag(Prefs.DYNAMIC, false) + Prefs.flag(Prefs.ANIM, true)
                + Prefs.flag(Prefs.ANIM2, false);
    }

    static void apply(Activity a) {
        if (index() > 0 && !Prefs.flag(Prefs.DYNAMIC, false)) a.getTheme().applyStyle(STYLES[index()], true);
    }

    /** Переходы цветов для крупных фигур: у «Заката» красный → оранжевый → жёлтый. */
    static int[] gradient(Context c) {
        if (index() == SUNSET && !Prefs.flag(Prefs.DYNAMIC, false)) {
            return new int[]{0xFFD32F2F, 0xFFF57C00, 0xFFFBC02D};
        }
        int fill = container(c);
        return new int[]{fill, fill};
    }

    private static int resolve(Context c, int attr) {
        TypedValue v = new TypedValue();
        c.getTheme().resolveAttribute(attr, v, true);
        return v.data;
    }

    static int primary(Context c) {
        return resolve(c, androidx.appcompat.R.attr.colorPrimary);
    }

    static int onPrimary(Context c) {
        return resolve(c, com.google.android.material.R.attr.colorOnPrimary);
    }

    static int container(Context c) {
        return resolve(c, com.google.android.material.R.attr.colorPrimaryContainer);
    }

    static int onContainer(Context c) {
        if (index() == SUNSET && !Prefs.flag(Prefs.DYNAMIC, false)) return 0xFFFFFFFF;
        return resolve(c, com.google.android.material.R.attr.colorOnPrimaryContainer);
    }

    static int onSurface(Context c) {
        return resolve(c, com.google.android.material.R.attr.colorOnSurface);
    }

    static int card(Context c) {
        return resolve(c, com.google.android.material.R.attr.colorSurfaceVariant);
    }
}
