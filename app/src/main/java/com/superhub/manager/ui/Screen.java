package com.superhub.manager.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.superhub.manager.R;
import com.superhub.manager.net.Api;

import org.json.JSONObject;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

/** Прокручиваемый экран с индикатором загрузки и состояниями ошибок. */
public abstract class Screen extends Fragment {
    protected LinearLayout content;
    private View progress;
    protected Api api;
    private int busy;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        View v = inflater.inflate(R.layout.screen, container, false);
        content = v.findViewById(R.id.content);
        progress = v.findViewById(R.id.progress);
        busy = 0;
        return v;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        api = Api.current();
        if (requireActivity() instanceof MainActivity) {
            View scroll = view.findViewById(R.id.scroll);
            scroll.setPadding(0, 0, 0, Ui.dp(requireContext(), 100));
        }
        reload();
    }

    /** Заново строит экран. */
    protected abstract void reload();

    /** Фоновый запрос; результат приходит, только если экран ещё жив. */
    protected <T> void call(Callable<T> task, Api.Done<T> done) {
        View view = getView();
        if (view == null) return;
        busy++;
        progress.setVisibility(View.VISIBLE);
        Api.run(task, (result, error) -> {
            if (getView() != view) return;
            if (--busy <= 0) progress.setVisibility(View.GONE);
            done.done(result, error);
        });
    }

    /** Загрузка всего экрана: очищает и рисует заново или показывает ошибку. */
    protected void load(Callable<JSONObject> task, Consumer<JSONObject> render) {
        if (content.getChildCount() == 0) Ui.header(content, "Загрузка…");
        call(task, (json, error) -> {
            content.removeAllViews();
            if (error != null) {
                Ui.errorBlock(content, error);
                Ui.button(content, "Повторить", b -> reload());
            } else {
                render.accept(json);
                Anim.stagger(content);
            }
        });
    }

    /** Действие (кнопка): сообщение об успехе и обновление экрана. */
    protected void act(Callable<?> task, String success, boolean refresh) {
        call(task, (result, error) -> {
            if (error != null) {
                Ui.error(getActivity(), getView(), error);
                return;
            }
            Ui.snack(getView(), success);
            if (refresh) reload();
        });
    }

    /** Загружает выбранные на телефоне файлы в папку сервера. */
    protected void upload(java.util.List<android.net.Uri> files, String directory) {
        if (files == null || files.isEmpty()) return;
        if (api == null) api = Api.current();
        android.content.Context app = requireContext().getApplicationContext();
        Api server = api;
        Ui.snack(getView(), "Загрузка файлов: " + files.size() + "…");
        act(() -> {
            for (android.net.Uri f : files) com.superhub.manager.net.Upload.send(app, server, f, directory);
            return null;
        }, "Файлы загружены", true);
    }

    protected static JSONObject body(Object... pairs) {
        JSONObject o = new JSONObject();
        try {
            for (int i = 0; i + 1 < pairs.length; i += 2) o.put((String) pairs[i], pairs[i + 1]);
        } catch (org.json.JSONException e) {
            throw new IllegalArgumentException(e);
        }
        return o;
    }
}
