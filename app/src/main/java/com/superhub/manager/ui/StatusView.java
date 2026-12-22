package com.superhub.manager.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

/** Медленно крутящаяся волнистая фигура со значком состояния. Тап: замирает и становится кругом. */
final class StatusView extends View {
    static final int UNKNOWN = 0, ONLINE = 1, STARTING = 2, STOPPING = 3, OFFLINE = 4, DENIED = 5, NO_LINK = 6;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path();
    private final Path icon = new Path();
    private final Path part = new Path();
    private final PathMeasure measure = new PathMeasure();
    private final RectF arc = new RectF();
    private int state = UNKNOWN;
    private long changed = SystemClock.uptimeMillis();
    private long last = SystemClock.uptimeMillis();
    private float rotation;
    private float calm;
    private boolean frozen;
    private final Runnable resume = () -> {
        frozen = false;
        invalidate();
    };

    StatusView(Context c) {
        super(c);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        setOnClickListener(v -> {
            removeCallbacks(resume);
            frozen = !frozen;
            if (frozen) postDelayed(resume, 3000);
            if (Anim.on()) {
                animate().scaleX(0.92f).scaleY(0.92f).setDuration(110)
                        .withEndAction(() -> animate().scaleX(1f).scaleY(1f).setDuration(220).start()).start();
            }
            invalidate();
        });
        setContentDescription("Состояние сервера");
    }

    void setState(int next) {
        if (next == state) return;
        state = next;
        changed = SystemClock.uptimeMillis();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long now = SystemClock.uptimeMillis();
        float dt = Math.min(50, now - last) / 1000f;
        last = now;
        boolean animate = Anim.on();
        float target = frozen ? 1f : 0f;
        calm = animate ? calm + (target - calm) * Math.min(1f, dt * 8) : target;
        if (animate) rotation += dt * 0.35f * (1 - calm);

        float cx = getWidth() / 2f, cy = getHeight() / 2f, size = Math.min(cx, cy) * 0.98f;
        int[] colors = Palette.gradient(getContext());
        fill.setShader(new LinearGradient(0, 0, getWidth(), getHeight(), colors, null, Shader.TileMode.CLAMP));
        Shapes.path(shape, Shapes.WAVY, Shapes.CIRCLE, calm, cx, cy, size, rotation);
        canvas.drawPath(shape, fill);

        float t = (now - changed) / 1000f;
        float draw = animate ? Math.min(1f, t / 0.6f) : 1f;
        float u = size * 0.34f;
        line.setStrokeWidth(u * 0.22f);
        line.setColor(Palette.onContainer(getContext()));
        icon.rewind();
        canvas.save();
        canvas.translate(cx, cy);
        switch (state) {
            case ONLINE:
                icon.moveTo(-u * 0.8f, 0);
                icon.lineTo(-u * 0.2f, u * 0.6f);
                icon.lineTo(u * 0.85f, -u * 0.55f);
                if (animate && draw >= 1) {
                    float beat = 1f + 0.05f * (float) Math.sin(t * 3);
                    canvas.scale(beat, beat);
                }
                stroke(canvas, draw);
                break;
            case STARTING:
                if (animate) canvas.rotate(t * 220 % 360);
                arc.set(-u * 0.8f, -u * 0.8f, u * 0.8f, u * 0.8f);
                canvas.drawArc(arc, -50, 290 * draw, false, line);
                icon.moveTo(u * 0.2f, -u * 0.95f);
                icon.lineTo(u * 0.58f, -u * 0.6f);
                icon.lineTo(u * 0.1f, -u * 0.38f);
                stroke(canvas, draw);
                break;
            case STOPPING:
            case OFFLINE: {
                float wave = animate ? (float) Math.sin(t * (state == STOPPING ? 7 : 2)) : 0;
                float h = u * (0.62f + 0.1f * wave) * draw;
                canvas.drawLine(-u * 0.35f, -h, -u * 0.35f, h, line);
                float h2 = u * (0.62f - 0.1f * wave) * draw;
                canvas.drawLine(u * 0.35f, -h2, u * 0.35f, h2, line);
                break;
            }
            case DENIED:
                if (animate && t % 2.4f < 0.5f) canvas.translate((float) Math.sin(t * 50) * u * 0.08f, 0);
                arc.set(-u * 0.42f, -u * 0.95f, u * 0.42f, -u * 0.1f);
                canvas.drawArc(arc, 180, 180, false, line);
                icon.addRoundRect(-u * 0.65f, -u * 0.45f, u * 0.65f, u * 0.65f, u * 0.2f, u * 0.2f, Path.Direction.CW);
                stroke(canvas, draw);
                break;
            case NO_LINK:
                icon.moveTo(-u * 0.6f, -u * 0.6f);
                icon.lineTo(u * 0.6f, u * 0.6f);
                icon.moveTo(u * 0.6f, -u * 0.6f);
                icon.lineTo(-u * 0.6f, u * 0.6f);
                stroke(canvas, draw);
                break;
            default:
                for (int i = -1; i <= 1; i++) {
                    float jump = animate ? Math.max(0, (float) Math.sin(t * 6 - i)) * u * 0.25f : 0;
                    canvas.drawPoint(i * u * 0.55f, -jump, line);
                }
        }
        canvas.restore();
        if (animate && isShown()) postInvalidateOnAnimation();
    }

    /** Значок «прорисовывается» по контуру. */
    private void stroke(Canvas canvas, float progress) {
        measure.setPath(icon, false);
        do {
            part.rewind();
            measure.getSegment(0, measure.getLength() * progress, part, true);
            canvas.drawPath(part, line);
        } while (measure.nextContour());
    }
}
