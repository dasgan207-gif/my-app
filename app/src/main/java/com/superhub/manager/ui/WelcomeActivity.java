package com.superhub.manager.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.superhub.manager.R;
import com.superhub.manager.data.Prefs;

public class WelcomeActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (Prefs.flag(Prefs.WELCOMED, false)) {
            open(Prefs.loggedIn() ? MainActivity.class : AuthActivity.class);
            return;
        }
        setContentView(R.layout.activity_welcome);
        Anim.pop(findViewById(R.id.blob));
        Anim.appear(findViewById(R.id.title), 3);
        Anim.appear(findViewById(R.id.subtitle), 5);
        Anim.appear(findViewById(R.id.next), 7);
        Anim.press(findViewById(R.id.next));
        findViewById(R.id.next).setOnClickListener(v -> {
            Prefs.setFlag(Prefs.WELCOMED, true);
            open(AuthActivity.class);
        });
    }

    @SuppressWarnings("deprecation")
    private void open(Class<?> target) {
        startActivity(new Intent(this, target));
        finish();
        if (Anim.on()) overridePendingTransition(R.anim.slide_in, R.anim.fade_out);
        else overridePendingTransition(0, 0);
    }
}
