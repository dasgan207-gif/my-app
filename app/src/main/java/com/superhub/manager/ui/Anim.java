package com.superhub.manager.ui;

import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

import com.superhub.manager.data.Prefs;

/** Все анимации приложения; отключаются тумблером в настройках. */
final class Anim {
    static boolean on() {
        return Prefs.flag(Prefs.ANIM, true);
    }

    static void appear(View v, int index) {
        if (!on()) return;
        v.setAlpha(0f);
        v.setTranslationY(v.getResources().getDisplayMetrics().density * 16);
        v.animate().alpha(1f).translationY(0f).setStartDelay(Math.min(index, 8) * 35L).setDuration(260)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    static void stagger(ViewGroup g) {
        for (int i = 0; i < g.getChildCount(); i++) appear(g.getChildAt(i), i);
    }

    static void shake(View v) {
        if (!on()) return;
        float d = v.getResources().getDisplayMetrics().density * 10;
        ObjectAnimator.ofFloat(v, "translationX", 0, -d, d, -d * 0.7f, d * 0.7f, -d * 0.3f, 0)
                .setDuration(420).start();
    }

    static void pop(View v) {
        if (!on()) return;
        v.setScaleX(0.4f);
        v.setScaleY(0.4f);
        v.setAlpha(0f);
        v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(320)
                .setInterpolator(new DecelerateInterpolator(2f)).start();
    }

    @SuppressLint("ClickableViewAccessibility")
    static void press(View v) {
        v.setOnTouchListener((view, e) -> {
            if (!on()) return false;
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80).start();
            else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
            }
            return false;
        });
    }
}
