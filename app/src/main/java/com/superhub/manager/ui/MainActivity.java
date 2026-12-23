package com.superhub.manager.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.superhub.manager.R;
import com.superhub.manager.data.Prefs;
import com.superhub.manager.data.Server;
import com.superhub.manager.net.Api;
import com.superhub.manager.net.ConsoleSession;

public class MainActivity extends BaseActivity {
    private ConsoleSession console;
    private String sessionKey = "";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!Prefs.loggedIn()) {
            startActivity(new Intent(this, AuthActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        BottomNavigationView nav = findViewById(R.id.nav);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == nav.getSelectedItemId() && getSupportFragmentManager().findFragmentById(R.id.container) != null) {
                return true;
            }
            android.view.View icon = nav.findViewById(id);
            if (icon != null) Anim.pop(icon);
            show(id == R.id.nav_console ? new ConsoleFragment()
                    : id == R.id.nav_perms ? new PermissionsFragment()
                    : id == R.id.nav_settings ? new SettingsFragment() : new ControlFragment());
            return true;
        });
        if (Anim2.on()) emojiIcons(nav);
        if (state == null) show(new ControlFragment());
    }

    private boolean keyboard;

    /** Меню плавает над содержимым; при открытой клавиатуре прячется. */
    @Override
    protected void onKeyboard(boolean visible) {
        keyboard = visible;
        findViewById(R.id.nav_card).setVisibility(visible ? android.view.View.GONE : android.view.View.VISIBLE);
        Fragment f = getSupportFragmentManager().findFragmentById(R.id.container);
        if (f instanceof ConsoleFragment) ((ConsoleFragment) f).space(visible);
    }

    boolean keyboardOpen() {
        return keyboard;
    }

    private void emojiIcons(BottomNavigationView nav) {
        nav.setItemIconTintList(null);
        nav.setItemIconSize(Ui.dp(this, 32));
        int[] ids = {R.id.nav_control, R.id.nav_console, R.id.nav_perms, R.id.nav_settings};
        String[] names = {"bolt", "laptop", "crown", "gear"};
        for (int i = 0; i < ids.length; i++) {
            int id = ids[i];
            com.airbnb.lottie.LottieCompositionFactory.fromAsset(this, "anim2/" + names[i] + ".json")
                    .addListener(composition -> {
                        com.airbnb.lottie.LottieDrawable d = new com.airbnb.lottie.LottieDrawable();
                        d.setComposition(composition);
                        d.setRepeatCount(com.airbnb.lottie.LottieDrawable.INFINITE);
                        nav.getMenu().findItem(id).setIcon(d);
                        d.playAnimation();
                    });
        }
    }

    private void show(Fragment f) {
        FragmentTransaction t = getSupportFragmentManager().beginTransaction();
        if (Anim.on()) t.setCustomAnimations(R.anim.fade_in_up, R.anim.fade_out);
        t.replace(R.id.container, f).commit();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!Prefs.loggedIn()) {
            finish();
            return;
        }
        console();
        console.start();
    }

    @Override
    protected void onStop() {
        if (console != null) console.stop();
        super.onStop();
    }

    /** Сессия пересоздаётся, если сменили ключ, сервер или панель. */
    ConsoleSession console() {
        Server s = Prefs.server();
        String key = s.panel + s.id + s.key;
        if (console == null || !key.equals(sessionKey)) {
            if (console != null) console.stop();
            console = new ConsoleSession(this, new Api(s));
            sessionKey = key;
        }
        return console;
    }
}
