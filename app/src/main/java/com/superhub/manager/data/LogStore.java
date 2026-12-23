package com.superhub.manager.data;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Журнал консоли: по файлу на каждый час, файлы и строки старше выбранного срока удаляются. */
public final class LogStore {
    public static final int[] HOURS = {24, 48, 72, 128, 256};

    private static long keepMs() {
        return Prefs.number(Prefs.KEEP_HOURS, 72) * HOUR;
    }
    private static final long HOUR = 3600_000;

    private final File dir;

    public LogStore(Context c, Server s) {
        dir = new File(c.getFilesDir(), "logs/" + s.panel.replaceAll("[^A-Za-z0-9]", "_") + "_" + s.id);
    }

    public synchronized void append(String line) {
        long now = System.currentTimeMillis();
        if (!dir.exists() && !dir.mkdirs()) return;
        File f = new File(dir, (now / HOUR) + ".log");
        boolean newHour = !f.exists();
        try (Writer w = new OutputStreamWriter(new FileOutputStream(f, true), StandardCharsets.UTF_8)) {
            w.write(now + "\t" + line.replace('\n', ' ') + "\n");
        } catch (IOException ignored) {
            return;
        }
        if (newHour) prune();
    }

    public synchronized void prune() {
        File[] files = dir.listFiles();
        if (files == null) return;
        long limit = System.currentTimeMillis() - keepMs();
        for (File f : files) {
            long hour = parse(f.getName().replace(".log", ""));
            if ((hour + 1) * HOUR < limit) f.delete();
        }
    }

    /** Последние max строк за выбранный срок в формате "время\tтекст". */
    public synchronized List<String> read(int max) {
        prune();
        ArrayDeque<String> out = new ArrayDeque<>();
        File[] files = dir.listFiles();
        if (files == null) return new ArrayList<>();
        Arrays.sort(files);
        long limit = System.currentTimeMillis() - keepMs();
        for (File f : files) {
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    int tab = line.indexOf('\t');
                    if (tab < 0 || parse(line.substring(0, tab)) < limit) continue;
                    out.add(line);
                    if (out.size() > max) out.poll();
                }
            } catch (IOException ignored) {
            }
        }
        return new ArrayList<>(out);
    }

    private static long parse(String s) {
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static void clearAll(Context c) {
        delete(new File(c.getFilesDir(), "logs"));
    }

    private static void delete(File f) {
        File[] children = f.listFiles();
        if (children != null) for (File x : children) delete(x);
        f.delete();
    }
}
