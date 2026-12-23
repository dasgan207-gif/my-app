package com.superhub.manager.ui;

import android.content.Intent;

import com.superhub.manager.R;
import com.superhub.manager.data.Prefs;

/** Корневой список настроек, как в настройках Pixel. */
public class SettingsFragment extends Screen {
    @Override
    protected void reload() {
        content.removeAllViews();
        Ui.title(content, "Настройки");
        android.widget.LinearLayout me = Ui.card(content);
        AvatarView avatar = new AvatarView(requireContext());
        android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                Ui.dp(requireContext(), 96), Ui.dp(requireContext(), 96));
        lp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        me.addView(avatar, lp);
        Ui.text(me, Prefs.nick(), 22).setGravity(android.view.Gravity.CENTER);
        Ui.outlined(me, "Аватарка и форма", x -> open(SettingsActivity.PROFILE, 0));
        avatar.setOnClickListener(x -> open(SettingsActivity.PROFILE, 0));
        Ui.header(content, "Подключение");
        Ui.row(content, R.drawable.ic_key, "API и доступ", "Ключ, Server ID, панель, проверка",
                () -> open(SettingsActivity.API, 0));
        Ui.header(content, "Сервер");
        String[][] server = {
                {"Общие", "Имя, SFTP, переустановка"},
                {"Запуск", "Версия Java, ядро, переменные"},
                {"Бэкапы", "Создание и восстановление"},
                {"Сеть", "Порты и адреса"},
                {"Базы данных", "MySQL"},
                {"Расписания", "Автозадачи"},
                {"Файлы", "Просмотр и редактирование"},
                {"Журнал действий", "Кто и что делал"},
                {"Плагины", "Загрузка, отключение, удаление"}};
        int[] icons = {R.drawable.ic_tune, R.drawable.ic_play_arrow, R.drawable.ic_backup, R.drawable.ic_lan,
                R.drawable.ic_storage, R.drawable.ic_schedule, R.drawable.ic_folder, R.drawable.ic_history, R.drawable.ic_check_plugin};
        for (int i = 0; i < server.length; i++) {
            int tab = i;
            Ui.row(content, icons[i], server[i][0], server[i][1], () -> open(SettingsActivity.SERVER, tab));
        }
        Ui.header(content, "Приложение");
        Ui.row(content, R.drawable.ic_palette, "Приложение", "Темы, анимации, подсказки, аккаунт",
                () -> open(SettingsActivity.APP, 0));
        Ui.row(content, R.drawable.ic_description, "Сведения", "Приложение, аккаунт, версия",
                () -> open(SettingsActivity.ABOUT, 0));
        Anim.stagger(content);
    }

    @Override
    public void onStart() {
        super.onStart();
        // после смены ключа или сервера обновляем подписи
        if (getView() != null && content.getChildCount() > 0) reload();
    }

    @SuppressWarnings("deprecation")
    private void open(String page, int tab) {
        startActivity(new Intent(requireContext(), SettingsActivity.class)
                .putExtra("page", page).putExtra("tab", tab));
        if (Anim.on()) requireActivity().overridePendingTransition(R.anim.slide_in, R.anim.fade_out);
    }
}
