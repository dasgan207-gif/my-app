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

    /** Отступ под плавающее меню. */
    void space(boolean keyboard) {
        View v = getView();
        if (v == null) return;
        int side = Ui.dp(requireContext(), 12);
        v.setPadding(side, side, side, keyboard ? side : Ui.dp(requireContext(), 98));
    }

    @Override
    public void onResume() {
        super.onResume();
        space(((MainActivity) requireActivity()).keyboardOpen());
        session = ((MainActivity) requireActivity()).console();
        log.setText("");
        android.text.SpannableStringBuilder all = new android.text.SpannableStringBuilder();
        for (String line : session.lines()) {
            all.append(Ansi.format(line)).append("\n");
            Suggest.track(players, Ansi.plain(line));
        }
        log.setText(all, TextView.BufferType.EDITABLE);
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
        int start = log.length();
        log.append(Ansi.format(line));
        log.append("\n");
        fade(start, log.length());
        Suggest.track(players, Ansi.plain(line));
        // не даём тексту расти бесконечно
        if (log.length() > 80_000) {
            log.setText(log.getText().subSequence(log.length() - 60_000, log.length()), TextView.BufferType.EDITABLE);
        }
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

    private long faded;

    private void fade(int start, int end) {
        long now = android.os.SystemClock.uptimeMillis();
        // при потоке сообщений анимируем не чаще, чем раз в 80 мс
        if (!Anim.on() || now - faded < 80 || !(log.getText() instanceof android.text.Spannable)) return;
        faded = now;
        android.text.Spannable text = (android.text.Spannable) log.getText();
        FadeSpan span = new FadeSpan();
        text.setSpan(span, start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(350);
        a.addUpdateListener(x -> {
            int at = text.getSpanStart(span);
            if (at < 0) return;
            span.alpha = (float) x.getAnimatedValue();
            if (span.alpha >= 1f) text.removeSpan(span);
            else text.setSpan(span, at, text.getSpanEnd(span), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        });
        a.start();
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
            if (e == null) {
                command.setText("");
                session.echo(cmd);
            }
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
                        .append(Ansi.plain(s.substring(tab + 1))).append('\n');
            }
            return b.toString();
        }, (text, e) -> {
            if (getView() == null) return;
            if (text == null || text.isEmpty()) {
                Ui.snack(getView(), "Сохранённых записей за выбранный срок нет");
                return;
            }
            LinearLayout box = Ui.box(requireContext());
            TextView t = Ui.text(box, text, 11);
            t.setTextIsSelectable(true);
            ScrollView s = new ScrollView(requireContext());
            s.addView(box);
            new MaterialAlertDialogBuilder(requireContext()).setTitle("Сохранённый журнал").setView(s)
                    .setPositiveButton("Закрыть", null)
                    .setNeutralButton("Копировать", (d, w) -> Ui.copy(getView(), text)).show();
            s.post(() -> s.fullScroll(View.FOCUS_DOWN));
        });
    }
}
