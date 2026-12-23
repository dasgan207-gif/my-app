package com.superhub.manager.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;

import com.superhub.manager.data.Prefs;

/** Два окна рядом: по четыре примера старых и новых анимаций. */
public class AnimationsFragment extends Screen {
    @Override
    protected void reload() {
        content.removeAllViews();
        Context c = requireContext();
        LinearLayout card = Ui.card(content);
        Ui.toggle(card, "Анимации", Prefs.flag(Prefs.ANIM, true), on -> {
            Prefs.setFlag(Prefs.ANIM, on);
            reload();
        });
        Ui.toggle(card, "Включить 2.0 анимации", Prefs.flag(Prefs.ANIM2, false), on -> {
            Prefs.setFlag(Prefs.ANIM2, on);
            reload();
        });

        LinearLayout columns = new LinearLayout(c);
        content.addView(columns, new LinearLayout.LayoutParams(-1, -2));
        String[] names = {"Удаление", "Перезапуск", "Kill", "Права"};
        SceneView.Scene[] scenes = {SceneView.Scene.TRASH, SceneView.Scene.RESTART, SceneView.Scene.KILL, SceneView.Scene.SHIELD};
        String[] modern = {"trash", "rocket", "boom", "crown"};
        for (int side = 0; side < 2; side++) {
            LinearLayout wrap = new LinearLayout(c);
            wrap.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.setMargins(Ui.dp(c, 4), 0, Ui.dp(c, 4), 0);
            columns.addView(wrap, lp);
            LinearLayout column = Ui.card(wrap);
            column.setPadding(Ui.dp(c, 8), Ui.dp(c, 12), Ui.dp(c, 8), Ui.dp(c, 12));
            Ui.text(column, side == 0 ? "Старые" : "2.0", 20).setGravity(Gravity.CENTER);
            for (int i = 0; i < names.length; i++) {
                View sample = side == 0 ? new SceneView(c, scenes[i]) : Anim2.view(c, modern[i]);
                column.addView(sample, new LinearLayout.LayoutParams(-1, Ui.dp(c, 100)));
                Ui.text(column, names[i], 12).setGravity(Gravity.CENTER);
            }
        }
        Anim.stagger(content);
    }
}
