package com.superhub.manager.ui;

import android.graphics.Path;

/** Фигуры как радиус от угла: любую можно плавно превратить в любую другую. */
final class Shapes {
    static final String[] NAMES = {"Круг", "Волна", "Сквиркл", "Шестиугольник", "Цветок", "Звезда", "Треугольник"};
    static final int CIRCLE = 0;
    static final int WAVY = 1;

    private static double radius(int shape, double a) {
        switch (shape) {
            case 1:
                return 0.92 + 0.08 * Math.cos(12 * a);
            case 2:
                return 0.86 * Math.pow(Math.pow(Math.abs(Math.cos(a)), 4) + Math.pow(Math.abs(Math.sin(a)), 4), -0.25);
            case 3: {
                double s = Math.PI / 3;
                double m = ((a % s) + s) % s;
                return 0.98 * Math.cos(s / 2) / Math.cos(m - s / 2);
            }
            case 4:
                return 0.86 + 0.14 * Math.cos(6 * a);
            case 5:
                return 0.8 + 0.2 * Math.cos(5 * (a + Math.PI / 2));
            case 6:
                return 0.82 + 0.18 * Math.cos(3 * (a + Math.PI / 2));
            default:
                return 0.96;
        }
    }

    static void path(Path out, int from, int to, float t, float cx, float cy, float size, float rotation) {
        out.rewind();
        for (int i = 0; i < 180; i++) {
            double a = Math.PI * 2 * i / 180;
            double r = size * (radius(from, a) * (1 - t) + radius(to, a) * t);
            float x = cx + (float) (r * Math.cos(a + rotation));
            float y = cy + (float) (r * Math.sin(a + rotation));
            if (i == 0) out.moveTo(x, y);
            else out.lineTo(x, y);
        }
        out.close();
    }
}
