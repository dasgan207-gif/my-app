package com.superhub.manager.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.View;

/** Зацикленная картинка над вопросом «вы уверены?». */
final class SceneView extends View {
    enum Scene {TRASH, STOP, RESTART, KILL, RESTORE, REINSTALL, LOGOUT, SHIELD, KEY}

    private final Scene scene;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final long start = SystemClock.uptimeMillis();
    private int main, soft, ink;

    SceneView(Context c, Scene scene) {
        super(c);
        this.scene = scene;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onDraw(Canvas c) {
        main = Palette.primary(getContext());
        soft = Palette.container(getContext());
        ink = Palette.onSurface(getContext());
        boolean animate = Anim.on();
        float time = animate ? (SystemClock.uptimeMillis() - start) / 1000f : 1.2f;
        float t = time % 3f / 3f;
        // всё рисуется в поле 200×130
        float k = Math.min(getWidth() / 200f, getHeight() / 130f);
        c.translate((getWidth() - 200 * k) / 2, (getHeight() - 130 * k) / 2);
        c.scale(k, k);
        switch (scene) {
            case TRASH: trash(c, t); break;
            case STOP: stop(c, t); break;
            case RESTART: restart(c, time); break;
            case KILL: kill(c, t); break;
            case RESTORE:
                fill(soft);
                c.drawCircle(100, 65, 52, p);
                stroke(main, 6);
                hand(c, -t * 360, 38);
                hand(c, -t * 30, 24);
                c.drawArc(30, -5, 170, 135, 200 - t * 360, 80, false, p);
                break;
            case REINSTALL:
                gear(c, 78, 60, 30, time * 80);
                gear(c, 132, 84, 22, -time * 110);
                break;
            case LOGOUT: {
                fill(soft);
                c.drawRoundRect(45, 15, 105, 120, 8, 8, p);
                fill(main);
                c.drawCircle(93, 70, 4, p);
                float x = lerp(70, 165, ease(t * 1.4f));
                stroke(ink, 7);
                c.drawLine(x - 30, 65, x, 65, p);
                c.drawLine(x - 12, 53, x, 65, p);
                c.drawLine(x - 12, 77, x, 65, p);
                break;
            }
            case SHIELD: {
                float bounce = 1 + 0.06f * (float) Math.sin(time * 5);
                c.scale(bounce, bounce, 100, 65);
                path.rewind();
                path.moveTo(100, 10);
                path.lineTo(148, 28);
                path.quadTo(146, 95, 100, 120);
                path.quadTo(54, 95, 52, 28);
                path.close();
                fill(soft);
                c.drawPath(path, p);
                stroke(main, 9);
                float d = ease(t * 2);
                c.drawLine(78, 64, lerp(78, 94, d * 2), lerp(64, 80, d * 2), p);
                if (d > 0.5f) c.drawLine(94, 80, lerp(94, 124, d * 2 - 1), lerp(80, 50, d * 2 - 1), p);
                break;
            }
            case KEY:
                c.rotate((float) Math.sin(time * 3) * 25, 100, 65);
                stroke(main, 12);
                c.drawCircle(68, 65, 24, p);
                c.drawLine(92, 65, 160, 65, p);
                c.drawLine(140, 65, 140, 86, p);
                c.drawLine(158, 65, 158, 80, p);
                break;
        }
        if (animate && isShown()) postInvalidateOnAnimation();
    }

    /** Кольцо питания плавно гаснет, в центре вырастает квадрат «стоп». */
    private void stop(Canvas c, float t) {
        float off = ease(t * 1.8f);
        fill(soft);
        c.drawCircle(100, 65, 56, p);
        stroke(main, 9);
        c.drawArc(52, 17, 148, 113, -90, 360 * (1 - off), false, p);
        fill(main);
        float s = 6 + 18 * ease((t - 0.35f) * 3);
        c.drawRoundRect(100 - s, 65 - s, 100 + s, 65 + s, 7, 7, p);
        float wave = ease((t - 0.62f) * 3);
        if (wave > 0 && wave < 1) {
            stroke(main, 4 * (1 - wave));
            c.drawCircle(100, 65, 56 + 14 * wave, p);
        }
    }

    /** Две дуги со стрелками догоняют друг друга вокруг сервера. */
    private void restart(Canvas c, float time) {
        float beat = 1 + 0.06f * (float) Math.sin(time * 6);
        fill(soft);
        c.drawCircle(100, 65, 30 * beat, p);
        for (int i = 0; i < 3; i++) {
            fill(main);
            c.drawRoundRect(86, 52 + i * 10, 114, 58 + i * 10, 3, 3, p);
        }
        c.save();
        c.rotate(time * 170 % 360, 100, 65);
        for (int i = 0; i < 2; i++) {
            stroke(main, 8);
            c.drawArc(48, 13, 152, 117, i * 180 + 10, 130, false, p);
            double a = Math.toRadians(i * 180 + 140);
            float x = 100 + 52 * (float) Math.cos(a), y = 65 + 52 * (float) Math.sin(a);
            float tx = -(float) Math.sin(a), ty = (float) Math.cos(a);
            float rx = (float) Math.cos(a), ry = (float) Math.sin(a);
            path.rewind();
            path.moveTo(x + tx * 15, y + ty * 15);
            path.lineTo(x + rx * 11, y + ry * 11);
            path.lineTo(x - rx * 11, y - ry * 11);
            path.close();
            fill(main);
            c.drawPath(path, p);
        }
        c.restore();
    }

    /** Молния бьёт в сервер, и он рассыпается на кусочки. */
    private void kill(Canvas c, float t) {
        float burst = ease((t - 0.45f) * 2.2f);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 4; col++) {
                float x = 68 + col * 16 + (col - 1.5f) * 45 * burst;
                float y = 58 + row * 18 + (row - 0.6f) * 22 * burst + 40 * burst * burst;
                c.save();
                c.rotate((col - row) * 60 * burst, x + 7, y + 7);
                fill((col + row) % 2 == 0 ? main : soft);
                p.setAlpha((int) (255 * (1 - burst * 0.9f)));
                c.drawRoundRect(x, y, x + 15, y + 15, 4, 4, p);
                c.restore();
            }
        }
        if (t < 0.58f) {
            float y = lerp(-75, -2, ease(t * 2.4f));
            path.rewind();
            path.moveTo(108, y);
            path.lineTo(84, y + 36);
            path.lineTo(99, y + 36);
            path.lineTo(90, y + 64);
            path.lineTo(122, y + 25);
            path.lineTo(105, y + 25);
            path.close();
            fill(0xFFFFA000);
            c.drawPath(path, p);
        }
    }

    /** Файлы летят в корзину, курсор кликает по ней, и они исчезают. */
    private void trash(Canvas c, float t) {
        boolean click = t > 0.66f && t < 0.76f;
        for (int i = 0; i < 3; i++) {
            float f = clamp((t - i * 0.12f) / 0.35f);
            if (f <= 0 || f >= 1) continue;
            float x = lerp(18 + i * 8, 128, f);
            float y = lerp(75 - i * 14, 55, f) - (float) Math.sin(f * Math.PI) * 45;
            c.save();
            c.rotate(f * 200, x, y);
            file(c, x, y, 1 - f * 0.45f);
            c.restore();
        }
        fill(main);
        c.drawRoundRect(105, 55, 155, 120, 10, 10, p);
        stroke(soft, 4);
        for (int x = 118; x <= 142; x += 12) c.drawLine(x, 68, x, 108, p);
        float open = t < 0.6f ? clamp(t * 6) : 1 - clamp((t - 0.6f) * 8);
        c.save();
        c.rotate(open * 35, 158, 50);
        fill(main);
        c.drawRoundRect(100, 44, 160, 53, 4, 4, p);
        c.drawRoundRect(120, 36, 140, 46, 4, 4, p);
        c.restore();
        // после клика файлы «удаляются» из корзины частицами
        if (t > 0.74f) {
            float f = (t - 0.74f) / 0.26f;
            fill(soft);
            for (int i = 0; i < 7; i++) {
                double a = Math.PI + Math.PI * (i + 0.5) / 7;
                c.drawCircle(130 + (float) Math.cos(a) * 55 * f, 50 + (float) Math.sin(a) * 45 * f, 7 * (1 - f), p);
            }
        }
        float m = ease((t - 0.3f) * 3);
        cursor(c, lerp(188, 134, m), lerp(20, 85, m), click);
    }

    private void file(Canvas c, float x, float y, float s) {
        fill(soft);
        c.drawRoundRect(x - 13 * s, y - 17 * s, x + 13 * s, y + 17 * s, 4, 4, p);
        stroke(main, 2.5f);
        for (int i = -1; i <= 1; i++) c.drawLine(x - 7 * s, y + i * 8 * s, x + 7 * s, y + i * 8 * s, p);
    }

    private void cursor(Canvas c, float x, float y, boolean click) {
        if (click) {
            stroke(main, 3);
            c.drawCircle(x, y, 15, p);
        }
        path.rewind();
        path.moveTo(x, y);
        path.lineTo(x, y + 30);
        path.lineTo(x + 8, y + 23);
        path.lineTo(x + 14, y + 35);
        path.lineTo(x + 20, y + 32);
        path.lineTo(x + 14, y + 21);
        path.lineTo(x + 23, y + 20);
        path.close();
        fill(ink);
        c.drawPath(path, p);
    }

    private void server(Canvas c, float x, float y, float off) {
        for (int i = 0; i < 3; i++) {
            fill(soft);
            c.drawRoundRect(x, y + i * 21, x + 60, y + i * 21 + 17, 6, 6, p);
            fill(off * 4 > i + 1 ? 0xFF9E9E9E : 0xFF43A047);
            c.drawCircle(x + 12, y + i * 21 + 8.5f, 4, p);
        }
    }

    private void hand(Canvas c, float degrees, float length) {
        double a = Math.toRadians(degrees - 90);
        c.drawLine(100, 65, 100 + length * (float) Math.cos(a), 65 + length * (float) Math.sin(a), p);
    }

    private void gear(Canvas c, float x, float y, float r, float angle) {
        c.save();
        c.rotate(angle % 360, x, y);
        fill(main);
        for (int i = 0; i < 8; i++) {
            c.drawRoundRect(x - r * 0.18f, y - r * 1.3f, x + r * 0.18f, y, 3, 3, p);
            c.rotate(45, x, y);
        }
        c.drawCircle(x, y, r, p);
        fill(soft);
        c.drawCircle(x, y, r * 0.42f, p);
        c.restore();
    }

    private void fill(int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
    }

    private void stroke(int color, float width) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(width);
        p.setColor(color);
    }

    private static float clamp(float v) {
        return Math.max(0, Math.min(1, v));
    }

    private static float ease(float v) {
        float x = clamp(v);
        return x * x * (3 - 2 * x);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * clamp(t);
    }
}
