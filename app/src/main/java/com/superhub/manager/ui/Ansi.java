package com.superhub.manager.ui;

import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Цвета консоли: ANSI-последовательности, коды § из Minecraft и подсветка по уровню. */
final class Ansi {
    private static final Pattern CODE = Pattern.compile("\u001B\\[([0-9;]*)m|§([0-9a-fk-orx])");
    private static final int[] BASIC = {0xFF7F8577, 0xFFFF6B68, 0xFF8FD87A, 0xFFF2C94C, 0xFF6CA8FF, 0xFFD58CFF, 0xFF56D4DD, 0xFFDCE8C4};
    private static final int[] MINECRAFT = {0xFF6F6F6F, 0xFF4C6FFF, 0xFF3CC45A, 0xFF35B8B8, 0xFFD9534F, 0xFFC061CB,
            0xFFFFAA00, 0xFFB0B0B0, 0xFF8A8A8A, 0xFF7D9BFF, 0xFF7CFC7C, 0xFF6EF0F0, 0xFFFF7B7B, 0xFFFF8CF0, 0xFFFFF176, 0xFFFFFFFF};

    static String plain(String raw) {
        return CODE.matcher(raw).replaceAll("");
    }

    static CharSequence format(String raw) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        Matcher m = CODE.matcher(raw);
        int last = 0, color = 0;
        boolean bold = false, colored = false;
        while (m.find()) {
            append(out, raw.substring(last, m.start()), color, bold);
            last = m.end();
            if (m.group(2) != null) {
                int digit = Character.digit(m.group(2).charAt(0), 16);
                if (digit >= 0) color = MINECRAFT[digit];
                else if (m.group(2).equals("l")) bold = true;
                else if (m.group(2).equals("r")) {
                    color = 0;
                    bold = false;
                }
            } else {
                String[] parts = m.group(1).split(";");
                for (int i = 0; i < parts.length; i++) {
                    int n = number(parts[i]);
                    if (n == 0) {
                        color = 0;
                        bold = false;
                    } else if (n == 1) bold = true;
                    else if (n == 39) color = 0;
                    else if (n >= 30 && n <= 37) color = BASIC[n - 30];
                    else if (n >= 90 && n <= 97) color = BASIC[n - 90];
                    else if (n == 38 && i + 2 < parts.length && number(parts[i + 1]) == 5) {
                        color = indexed(number(parts[i + 2]));
                        i += 2;
                    } else if (n == 38 && i + 4 < parts.length && number(parts[i + 1]) == 2) {
                        color = 0xFF000000 | number(parts[i + 2]) << 16 | number(parts[i + 3]) << 8 | number(parts[i + 4]);
                        i += 4;
                    }
                }
            }
            colored |= color != 0;
        }
        append(out, raw.substring(last), color, bold);
        if (!colored) {
            int tint = level(out.toString());
            if (tint != 0) out.setSpan(new ForegroundColorSpan(tint), 0, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return out;
    }

    private static int level(String s) {
        if (s.startsWith("> ")) return 0xFF56D4DD;
        if (s.contains("ERROR") || s.contains("SEVERE") || s.contains("Exception")) return 0xFFFF6B68;
        if (s.contains("WARN")) return 0xFFF2C94C;
        if (s.contains("joined the game")) return 0xFF8FD87A;
        if (s.contains("left the game")) return 0xFF9AA08C;
        if (s.contains("Daemon]")) return 0xFFFFCC66;
        return 0;
    }

    private static int indexed(int n) {
        if (n < 16) return BASIC[n % 8];
        if (n > 231) {
            int g = 8 + (n - 232) * 10;
            return 0xFF000000 | g << 16 | g << 8 | g;
        }
        n -= 16;
        return 0xFF000000 | (n / 36 * 51) << 16 | (n / 6 % 6 * 51) << 8 | n % 6 * 51;
    }

    private static int number(String s) {
        try {
            return s.isEmpty() ? 0 : Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static void append(SpannableStringBuilder out, String text, int color, boolean bold) {
        int start = out.length();
        out.append(text);
        if (start == out.length()) return;
        if (color != 0) out.setSpan(new ForegroundColorSpan(color), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (bold) out.setSpan(new StyleSpan(Typeface.BOLD), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
}
