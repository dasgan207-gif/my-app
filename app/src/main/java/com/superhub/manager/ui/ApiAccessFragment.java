package com.superhub.manager.ui;

import android.widget.LinearLayout;

import com.superhub.manager.data.Prefs;
import com.superhub.manager.data.Server;
import com.superhub.manager.net.Api;

public class ApiAccessFragment extends Screen {
    @Override
    protected void reload() {
        content.removeAllViews();
        LinearLayout card = Ui.card(content);
        AuthActivity.ServerFields fields = new AuthActivity.ServerFields(card, Prefs.server());
        LinearLayout result = new LinearLayout(requireContext());
        result.setOrientation(LinearLayout.VERTICAL);
        Ui.outlined(card, "Проверить подключение", b -> check(fields, result, false));
        Ui.button(card, "Проверить и сохранить", b -> check(fields, result, true));
        card.addView(result, new LinearLayout.LayoutParams(-1, -2));
        Ui.text(content, "Ключ создаётся в панели: Account → API Credentials. Он хранится на устройстве в зашифрованном виде.", 13)
                .setPadding(Ui.dp(requireContext(), 8), Ui.dp(requireContext(), 16), 0, 0);
        Anim.stagger(content);
    }

    private void check(AuthActivity.ServerFields fields, LinearLayout result, boolean save) {
        Server s = fields.read();
        if (s == null) return;
        result.removeAllViews();
        call(() -> new Api(s).get("/resources"), (json, e) -> {
            result.removeAllViews();
            if (e != null) {
                Ui.errorBlock(result, e);
                return;
            }
            if (save) {
                Prefs.saveServer(s);
                api = new Api(s);
            }
            Ui.text(result, save ? "✓ Подключение работает, настройки сохранены" : "✓ Подключение работает", 16)
                    .setTextColor(requireContext().getColor(com.superhub.manager.R.color.online));
            Anim.stagger(result);
        });
    }
}
