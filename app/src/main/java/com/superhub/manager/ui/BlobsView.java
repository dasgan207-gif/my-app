package com.superhub.manager.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.View;

/** Анимированный задний фон первого запуска: медленно плавающие фигуры. */
final class BlobsView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    BlobsView(Context c) {
        super(c);
    }

    @Override
    protected void onDraw(Canvas c) {
        float t = Anim.on() ? SystemClock.uptimeMillis() % 120_000 / 1000f : 0;
        p.setColor(Palette.container(getContext()));
        p.setAlpha(110);
        float w = getWidth(), h = getHeight();
        for (int i = 0; i < 5; i++) {
            float x = w * (0.1f + 0.2f * i) + (float) Math.sin(t * 0.3f + i * 2) * w * 0.15f;
            float y = h * ((i * 0.37f + 0.1f) % 1f) + (float) Math.cos(t * 0.25f + i) * h * 0.08f;
            int shape = 1 + i % (Shapes.NAMES.length - 1);
            Shapes.path(path, shape, Shapes.CIRCLE, 0.3f, x, y, w * (0.14f + 0.05f * (i % 3)), t * 0.2f * (i % 2 == 0 ? 1 : -1));
            c.drawPath(path, p);
        }
        if (Anim.on() && isShown()) postInvalidateOnAnimation();
    }
}
