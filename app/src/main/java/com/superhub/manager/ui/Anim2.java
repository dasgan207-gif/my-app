package com.superhub.manager.ui;

import android.content.Context;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;

import com.airbnb.lottie.LottieAnimationView;
import com.airbnb.lottie.LottieDrawable;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.superhub.manager.R;
import com.superhub.manager.data.Prefs;

/** Анимации 2.0: эмодзи Google Noto (CC BY 4.0), проигрываются библиотекой Lottie. */
final class Anim2 {
    static boolean on() {
        return Anim.on() && Prefs.flag(Prefs.ANIM2, false);
    }

    static LottieAnimationView view(Context c, String name) {
        LottieAnimationView v = new LottieAnimationView(c);
        play(v, name);
        return v;
    }

    static void play(LottieAnimationView v, String name) {
        v.setAnimation("anim2/" + name + ".json");
        v.setRepeatCount(LottieDrawable.INFINITE);
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        v.playAnimation();
    }

    static String forIcon(int drawable) {
        if (drawable == R.drawable.ic_key) return "lock";
        if (drawable == R.drawable.ic_tune) return "gear";
        if (drawable == R.drawable.ic_play_arrow) return "rocket";
        if (drawable == R.drawable.ic_backup) return "package";
        if (drawable == R.drawable.ic_lan) return "globe";
        if (drawable == R.drawable.ic_storage) return "chart";
        if (drawable == R.drawable.ic_schedule) return "alarm";
        if (drawable == R.drawable.ic_folder) return "books";
        if (drawable == R.drawable.ic_history) return "hourglass";
        if (drawable == R.drawable.ic_palette) return "wand";
        if (drawable == R.drawable.ic_description) return "pencil";
        if (drawable == R.drawable.ic_person) return "cool";
        if (drawable == R.drawable.ic_lock) return "lock";
        if (drawable == R.drawable.ic_dns) return "laptop";
        if (drawable == R.drawable.ic_shield) return "crown";
        if (drawable == R.drawable.ic_check_plugin) return "plug";
        return "sparkles";
    }

    private static final String[][] ABOUT = {
            {"API и доступ", "API-ключ ptlc_ — это пропуск приложения в панель. Здесь меняют ключ, Server ID и адрес панели и проверяют связь."},
            {"Общие", "Название и описание сервера, данные для подключения по SFTP, сведения о лимитах и переустановка."},
            {"Запуск", "Версия Java, команда запуска и переменные, например файл ядра и его версия. Изменения применяются после перезапуска."},
            {"Бэкапы", "Копии файлов сервера. Их можно создать, скачать, защитить от удаления и восстановить."},
            {"Сеть", "IP-адреса и порты сервера. Основной порт используют игроки, дополнительные нужны плагинам."},
            {"Базы данных", "MySQL-базы для плагинов: адрес, логин и пароль."},
            {"Расписания", "Автозадачи по времени: команды, перезапуск и бэкапы."},
            {"Файлы", "Просмотр, редактирование и загрузка файлов сервера."},
            {"Плагины", "Файлы .jar из папки plugins. Их можно загрузить, отключить или удалить. Нужен перезапуск сервера."},
            {"Журнал действий", "Кто и когда что делал с сервером."},
            {"Приложение", "Темы, анимации, консоль и аккаунт на этом устройстве."},
            {"Сведения", "Название приложения, текущий аккаунт и версия."},
            {"Тема", "Светлое или тёмное оформление и цвета из обоев."},
            {"Цветовая тема", "Основной цвет кнопок, фона и значков."},
            {"Анимации", "Обычные анимации или 2.0, либо полное отключение движения."},
            {"Консоль", "Сколько часов хранить лог на телефоне и нужны ли подсказки команд."}};

    static String info(String title) {
        for (String[] a : ABOUT) if (title.startsWith(a[0])) return a[1];
        return null;
    }

    /** Окно: сверху анимация, снизу объяснение. */
    static void explain(Context c, String title, String animation, String text) {
        LinearLayout box = Ui.box(c);
        box.addView(view(c, animation), new LinearLayout.LayoutParams(-1, Ui.dp(c, 160)));
        Ui.text(box, text, 16).setGravity(Gravity.CENTER);
        new MaterialAlertDialogBuilder(c).setTitle(title).setView(box).setPositiveButton("Понятно", null).show();
    }
}
