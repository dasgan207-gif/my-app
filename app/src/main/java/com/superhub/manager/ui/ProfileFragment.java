package com.superhub.manager.ui;

import android.net.Uri;
import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;

import com.superhub.manager.R;
import com.superhub.manager.data.Avatars;
import com.superhub.manager.data.Prefs;

public class ProfileFragment extends Screen {
    private ActivityResultLauncher<String> picker;
    private AvatarView avatar;

    @Override
    public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        picker = registerForActivityResult(new ActivityResultContracts.GetContent(), this::picked);
    }

    @Override
    protected void reload() {
        content.removeAllViews();
        LinearLayout card = Ui.card(content);
        avatar = new AvatarView(requireContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(requireContext(), 180), Ui.dp(requireContext(), 180));
        lp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        card.addView(avatar, lp);
        Ui.text(card, Prefs.nick(), 24).setGravity(android.view.Gravity.CENTER);
        Ui.button(card, "Выбрать фото", b -> picker.launch("image/*"));
        Ui.outlined(card, "Убрать фото", b -> Ui.confirm(requireContext(), SceneView.Scene.TRASH, "Убрать фото?",
                "Вместо него снова будет первая буква ника.", () -> {
                    Avatars.remove(requireContext());
                    avatar.refresh();
                }));
        Ui.header(content, "Форма");
        for (int i = 0; i < Shapes.NAMES.length; i++) {
            int shape = i;
            Ui.row(content, R.drawable.ic_palette, Shapes.NAMES[i], "", () -> {
                Prefs.setNumber(Prefs.shapeKey(), shape);
                avatar.morph(shape);
                ((android.widget.ScrollView) content.getParent()).smoothScrollTo(0, 0);
            });
        }
        Anim.stagger(content);
    }

    private void picked(Uri uri) {
        if (uri == null) return;
        android.content.Context app = requireContext().getApplicationContext();
        call(() -> Avatars.save(app, uri), (ok, e) -> {
            if (e != null || !Boolean.TRUE.equals(ok)) Ui.snack(getView(), "Не удалось открыть картинку");
            else {
                avatar.refresh();
                Anim.pop(avatar);
            }
        });
    }
}
