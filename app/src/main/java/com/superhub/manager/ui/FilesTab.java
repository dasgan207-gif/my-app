package com.superhub.manager.ui;

import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.superhub.manager.R;
import com.superhub.manager.net.Api;

import org.json.JSONArray;
import org.json.JSONObject;

public class FilesTab extends Screen {
    private static final long MAX_EDIT = 200_000;
    private String dir = "/";
    private androidx.activity.result.ActivityResultLauncher<String> picker;

    @Override
    public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        picker = registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.GetMultipleContents(),
                this::picked);
        if (state != null) dir = state.getString("dir", "/");
    }

    private void picked(java.util.List<android.net.Uri> files) {
        upload(files, dir);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("dir", dir);
    }

    @Override
    protected void reload() {
        String requested = dir;
        load(() -> api.get("/files/list?directory=" + Api.enc(requested)), this::render);
    }

    private void open(String next) {
        dir = next;
        reload();
    }

    private String path(String name) {
        return dir.endsWith("/") ? dir + name : dir + "/" + name;
    }

    private void render(JSONObject json) {
        TextView where = Ui.header(content, dir);
        where.setTextIsSelectable(true);
        if (!dir.equals("/")) {
            Ui.outlined(content, "↑ Назад", b -> {
                int slash = dir.lastIndexOf('/');
                open(slash <= 0 ? "/" : dir.substring(0, slash));
            });
        }
        Ui.button(content, "Загрузить файлы с телефона", b -> picker.launch("*/*"));
        Ui.outlined(content, "Новая папка", b -> Ui.form(requireContext(), "Новая папка", new String[]{"Имя"}, null,
                v -> act(() -> api.post("/files/create-folder", body("root", dir, "name", v[0])), "Папка создана", true)));
        Ui.outlined(content, "Новый файл", b -> Ui.form(requireContext(), "Новый файл", new String[]{"Имя"}, null, v -> {
            if (!v[0].isEmpty()) editor(path(v[0]), "");
        }));
        for (JSONObject f : Ui.items(json)) {
            boolean file = f.optBoolean("is_file");
            String name = Ui.str(f, "name");
            Ui.row(content, file ? R.drawable.ic_description : R.drawable.ic_folder, name,
                    file ? Ui.size(f.optLong("size")) : "Папка", () -> menu(f, name, file));
        }
    }

    private void menu(JSONObject f, String name, boolean file) {
        boolean archive = file && (name.endsWith(".zip") || name.endsWith(".tar.gz"));
        String[] actions = archive ? new String[]{"Открыть", "Переименовать", "Удалить", "Распаковать"}
                : new String[]{file ? "Открыть" : "Открыть папку", "Переименовать", "Удалить"};
        Ui.choose(requireContext(), name, actions, i -> {
            if (i == 0) {
                if (!file) open(path(name));
                else if (f.optLong("size") > MAX_EDIT) Ui.snack(getView(), "Файл слишком большой, используйте SFTP");
                else {
                    String target = path(name);
                    call(() -> api.readFile(target), (text, e) -> {
                        if (e != null) Ui.error(getActivity(), getView(), e);
                        else if (text.indexOf('\0') >= 0) Ui.snack(getView(), "Это двоичный файл");
                        else editor(target, text);
                    });
                }
            } else if (i == 1) {
                Ui.form(requireContext(), "Переименовать", new String[]{"Новое имя"}, new String[]{name},
                        v -> act(() -> api.put("/files/rename", body("root", dir,
                                "files", new JSONArray().put(body("from", name, "to", v[0])))), "Переименовано", true));
            } else if (i == 3) {
                act(() -> api.post("/files/decompress", body("root", dir, "file", name)), "Архив распакован", true);
            } else {
                Ui.confirm(requireContext(), SceneView.Scene.TRASH, "Удалить?",
                        "Вы точно хотите удалить «" + name + "»? Файл нельзя будет восстановить.", () -> act(() -> api.post("/files/delete",
                        body("root", dir, "files", new JSONArray().put(name))), "Удалено", true));
            }
        });
    }

    private void editor(String file, String text) {
        EditText edit = new EditText(requireContext());
        edit.setText(text);
        edit.setTextSize(12);
        edit.setTypeface(android.graphics.Typeface.MONOSPACE);
        edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        edit.setGravity(android.view.Gravity.TOP);
        new MaterialAlertDialogBuilder(requireContext()).setTitle(file).setView(edit).setCancelable(false)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", (d, w) -> {
                    String content = edit.getText().toString();
                    act(() -> {
                        api.writeFile(file, content);
                        return null;
                    }, "Файл сохранён", true);
                }).show();
    }
}
