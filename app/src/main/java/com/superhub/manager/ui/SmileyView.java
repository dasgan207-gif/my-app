package com.superhub.manager.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

/** Смайлик: моргает сам, по нажатию делает оборот, подмигивает и возвращается. */
final class SmileyView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float spin = -1;

    SmileyView(Context c) {
        super(c);
        setContentDescription("Смайлик");
        setOnClickListener(v -> {
            if (spin >= 0 || !Anim.on()) return;
            ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
            a.setDuration(1500);
            a.addUpdateListener(x -> {
                float value = (float) x.getAnimatedValue();
                spin = value >= 1f ? -1 : value;
                invalidate();
            });
            a.start();
        });
    }

    @Override
    protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Math.min(cx, cy) * 0.9f;
        long now = SystemClock.uptimeMillis();
        if (spin >= 0) {
            float turn = Math.min(1, spin / 0.55f);
            c.rotate(360 * turn * turn * (3 - 2 * turn), cx, cy);
        }
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, getWidth(), getHeight(), Palette.gradient(getContext()), null,
                Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, p);
        p.setShader(null);
        p.setColor(Palette.onContainer(getContext()));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(r * 0.09f);
        boolean blink = Anim.on() && now % 3500 < 140;
        boolean wink = spin > 0.6f && spin < 0.92f;
        eye(c, cx - r * 0.33f, cy - r * 0.2f, r, blink);
        eye(c, cx + r * 0.33f, cy - r * 0.2f, r, blink || wink);
        p.setStyle(Paint.Style.STROKE);
        c.drawArc(cx - r * 0.5f, cy - r * 0.35f, cx + r * 0.5f, cy + r * 0.5f, 30, 120, false, p);
        if (Anim.on() && isShown()) postInvalidateDelayed(60);
    }

    private void eye(Canvas c, float x, float y, float r, boolean closed) {
        if (closed) {
            p.setStyle(Paint.Style.STROKE);
            c.drawLine(x - r * 0.12f, y, x + r * 0.12f, y, p);
        } else {
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(x, y, r * 0.11f, p);
        }
    }
}
