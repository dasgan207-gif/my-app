package com.superhub.manager.ui;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import androidx.annotation.NonNull;

/** Тема, отступы под системные панели и клавиатуру, пересоздание после смены темы. */
public abstract class BaseActivity extends AppCompatActivity {
    private String look;

    @Override
    protected void onCreate(Bundle state) {
        look = Palette.stamp();
        Palette.apply(this);
        super.onCreate(state);
    }

    @Override
    public void setContentView(int layout) {
        super.setContentView(layout);
        View root = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets i = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            onKeyboard(insets.isVisible(WindowInsetsCompat.Type.ime()));
            return WindowInsetsCompat.CONSUMED;
        });
    }

    protected void onKeyboard(boolean visible) {
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!look.equals(Palette.stamp())) recreate();
    }
}
