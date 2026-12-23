package com.superhub.manager.ui;

import android.content.pm.PackageManager;
import android.widget.LinearLayout;

import com.superhub.manager.R;
import com.superhub.manager.data.Prefs;

public class AboutFragment extends Screen {
    @Override
    protected void reload() {
        content.removeAllViews();
        SmileyView smile = new SmileyView(requireContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(requireContext(), 160), Ui.dp(requireContext(), 160));
        lp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        lp.topMargin = Ui.dp(requireContext(), 24);
        content.addView(smile, lp);
        Ui.text(content, getString(R.string.app_name) + " Manager", 28).setGravity(android.view.Gravity.CENTER);
        String version = "?";
        try {
            version = requireContext().getPackageManager()
                    .getPackageInfo(requireContext().getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        Ui.row(content, R.drawable.ic_description, "Приложение", getString(R.string.app_name) + " Manager", null);
        Ui.row(content, R.drawable.ic_person, "Текущий аккаунт", Prefs.nick(), null);
        Ui.row(content, R.drawable.ic_dns, "Сервер", Prefs.server().id + " · "
                + Prefs.server().panel.replace("https://", ""), null);
        Ui.row(content, R.drawable.ic_history, "Версия приложения", version, null);
        Ui.header(content, "Анимации 2.0: Google Noto Animated Emoji, лицензия CC BY 4.0. Проигрыватель Lottie (Apache 2.0).");
        Anim.stagger(content);
        Anim.pop(smile);
    }
}
