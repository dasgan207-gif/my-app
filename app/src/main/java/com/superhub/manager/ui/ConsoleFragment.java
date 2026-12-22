package com.superhub.manager.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.superhub.manager.R;
import com.superhub.manager.net.Api;
import com.superhub.manager.net.ConsoleSession;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ConsoleFragment extends Fragment implements ConsoleSession.Listener {
    private TextView log, state;
    private ScrollView scroll;
    private EditText command;
    private ConsoleSession session;
    private LinearLayout hints;
    private View hintsScroll;
    private final java.util.Set<String> players = new java.util.TreeSet<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle saved) {
        View v = inflater.inflate(R.layout.fragment_console, container, false);
        log = v.findViewById(R.id.log);
        state = v.findViewById(R.id.state);
        scroll = v.findViewById(R.id.scroll);
        command = v.findViewById(R.id.command);
        hints = v.findViewById(R.id.hints);
        hintsScroll = v.findViewById(R.id.hints_scroll);
        command.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                suggest(s.toString());
            }
        });
        v.findViewById(R.id.send).setOnClickListener(x -> send());
        Anim.press(v.findViewById(R.id.send));
        command.setOnEditorActionListener((t, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEND) return false;
            send();
            return true;
        });
        v.findViewById(R.id.history).setOnClickListener(x -> history());
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        session = ((MainActivity) requireActivity()).console();
        log.setText("");
        for (String line : session.lines()) {
            log.append(line + "\n");
            Suggest.track(players, line);
        }
        suggest(command.getText().toString());
        session.setListener(this);
        bottom();
    }

    @Override
    public void onPause() {
        session.setListener(null);
        super.onPause();
    }

    @Override
    public void onLine(String line) {
        boolean atBottom = log.getHeight() - scroll.getScrollY() - scroll.getHeight() < 200;
        log.append(line + "\n");
        Suggest.track(players, line);
        // не даём тексту расти бесконечно
        if (log.length() > 80_000) log.setText(log.getText().subSequence(log.length() - 60_000, log.length()));
        if (atBottom) bottom();
    }

    @Override
    public void onState(String s) {
        state.setText(s);
    }

    private void suggest(String text) {
        hints.removeAllViews();
        java.util.List<Suggest.Hint> list = com.superhub.manager.data.Prefs.flag(
                com.superhub.manager.data.Prefs.HINTS, true) ? Suggest.get(text, players) : new java.util.ArrayList<>();
        hintsScroll.setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
        for (Suggest.Hint h : list) {
            com.google.android.material.button.MaterialButton b = Ui.outlined(hints, h.label, x -> {
                command.setText(h.result);
                command.setSelection(command.length());
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, Ui.dp(requireContext(), 48));
            lp.setMarginEnd(Ui.dp(requireContext(), 6));
            b.setLayoutParams(lp);
            b.setAllCaps(false);
            Anim.appear(b, hints.getChildCount() - 1);
        }
    }

    private void bottom() {
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    private void send() {
        String text = command.getText().toString().trim();
        if (text.startsWith("/")) text = text.substring(1);
        if (text.isEmpty()) {
            Anim.shake(command);
            return;
        }
        String cmd = text;
        Api api = Api.current();
        Api.run(() -> api.post("/command", new JSONObject().put("command", cmd)), (r, e) -> {
            if (getView() == null) return;
            if (e == null) command.setText("");
            else {
                Anim.shake(command);
                Ui.error(getActivity(), getView(), e);
            }
        });
    }

    private void history() {
        Api.run(() -> {
            List<String> lines = session.store().read(2000);
            SimpleDateFormat f = new SimpleDateFormat("dd.MM HH:mm:ss", Locale.US);
            StringBuilder b = new StringBuilder();
            for (String s : lines) {
                int tab = s.indexOf('\t');
                b.append(f.format(new Date(Long.parseLong(s.substring(0, tab))))).append("  ")
                        .append(s.substring(tab + 1)).append('\n');
            }
            return b.toString();
        }, (text, e) -> {
            if (getView() == null) return;
            if (text == null || text.isEmpty()) {
                Ui.snack(getView(), "Сохранённых записей за 72 часа нет");
                return;
            }
            LinearLayout box = Ui.box(requireContext());
            TextView t = Ui.text(box, text, 11);
            t.setTextIsSelectable(true);
            ScrollView s = new ScrollView(requireContext());
            s.addView(box);
            new MaterialAlertDialogBuilder(requireContext()).setTitle("Журнал за 72 часа").setView(s)
                    .setPositiveButton("Закрыть", null)
                    .setNeutralButton("Копировать", (d, w) -> Ui.copy(getView(), text)).show();
            s.post(() -> s.fullScroll(View.FOCUS_DOWN));
        });
    }
}
