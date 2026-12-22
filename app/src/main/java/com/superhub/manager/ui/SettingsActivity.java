package com.superhub.manager.ui;

import android.os.Bundle;
import android.view.View;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.tabs.TabLayout;
import com.superhub.manager.R;

public class SettingsActivity extends BaseActivity {
    static final String API = "api";
    static final String SERVER = "server";
    static final String APP = "app";
    static final String PROFILE = "profile";
    static final String ABOUT = "about";
    private static final String[] TABS = {"Общие", "Запуск", "Бэкапы", "Сеть", "Базы", "Расписания", "Файлы", "Журнал"};

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_settings);
        MaterialToolbar bar = findViewById(R.id.toolbar);
        bar.setNavigationOnClickListener(v -> finish());
        String page = getIntent().getStringExtra("page");
        if (SERVER.equals(page)) {
            bar.setTitle("Настройки сервера");
            TabLayout tabs = findViewById(R.id.tabs);
            tabs.setVisibility(View.VISIBLE);
            for (String t : TABS) tabs.addTab(tabs.newTab().setText(t), false);
            boolean restored = state != null;
            int start = state == null ? getIntent().getIntExtra("tab", 0) : state.getInt("tab");
            boolean[] keep = {restored};
            tabs.addOnTabSelectedListener(new TabListener(i -> {
                if (!keep[0]) show(tab(i));
                keep[0] = false;
            }));
            tabs.post(() -> {
                TabLayout.Tab t = tabs.getTabAt(start);
                if (t != null) t.select();
            });
        } else {
            bar.setTitle(APP.equals(page) ? "Приложение" : PROFILE.equals(page) ? "Профиль"
                    : ABOUT.equals(page) ? "Сведения" : "API и доступ");
            if (state == null) {
                show(APP.equals(page) ? new AppSettingsFragment() : PROFILE.equals(page) ? new ProfileFragment()
                        : ABOUT.equals(page) ? new AboutFragment() : new ApiAccessFragment());
            }
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", Math.max(0, ((TabLayout) findViewById(R.id.tabs)).getSelectedTabPosition()));
    }

    private static Fragment tab(int i) {
        switch (i) {
            case 1: return new StartupTab();
            case 2: return new BackupsTab();
            case 3: return new NetworkTab();
            case 4: return new DatabasesTab();
            case 5: return new SchedulesTab();
            case 6: return new FilesTab();
            case 7: return new ActivityTab();
            default: return new GeneralTab();
        }
    }

    private void show(Fragment f) {
        FragmentTransaction t = getSupportFragmentManager().beginTransaction();
        if (Anim.on()) t.setCustomAnimations(R.anim.slide_in, R.anim.fade_out);
        t.replace(R.id.container, f).commit();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void finish() {
        super.finish();
        if (Anim.on()) overridePendingTransition(R.anim.fade_in_up, R.anim.slide_out);
    }
}
