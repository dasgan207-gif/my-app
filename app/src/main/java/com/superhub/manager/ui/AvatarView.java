package com.superhub.manager.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import com.superhub.manager.data.Avatars;
import com.superhub.manager.data.Prefs;

/** Аватарка выбранной формы; смена формы — плавное превращение с поворотом. */
final class AvatarView extends View {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint letter = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private Bitmap photo;
    private int from, to;
    private float t = 1f;

    AvatarView(Context c) {
        super(c);
        letter.setTextAlign(Paint.Align.CENTER);
        from = to = Math.floorMod(Prefs.number(Prefs.shapeKey(), 0), Shapes.NAMES.length);
        photo = Avatars.load(c);
        setContentDescription("Аватарка");
    }

    void refresh() {
        photo = Avatars.load(getContext());
        invalidate();
    }

    void morph(int shape) {
        from = to;
        to = shape;
        if (!Anim.on()) {
            t = 1;
            invalidate();
            return;
        }
        ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(650);
        a.setInterpolator(new OvershootInterpolator(1.6f));
        a.addUpdateListener(x -> {
            t = (float) x.getAnimatedValue();
            invalidate();
        });
        a.start();
    }

    @Override
    protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f, size = Math.min(cx, cy) * 0.94f;
        Shapes.path(path, from, to, t, cx, cy, size, 0);
        c.save();
        c.rotate((1 - t) * -60, cx, cy);
        if (photo != null) {
            BitmapShader shader = new BitmapShader(photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            float s = Math.max(getWidth() / (float) photo.getWidth(), getHeight() / (float) photo.getHeight());
            Matrix m = new Matrix();
            m.setScale(s, s);
            m.postTranslate(cx - photo.getWidth() * s / 2, cy - photo.getHeight() * s / 2);
            shader.setLocalMatrix(m);
            fill.setShader(shader);
            c.drawPath(path, fill);
        } else {
            fill.setShader(new LinearGradient(0, 0, getWidth(), getHeight(),
                    Palette.gradient(getContext()), null, Shader.TileMode.CLAMP));
            c.drawPath(path, fill);
            String nick = Prefs.nick();
            letter.setTextSize(size);
            letter.setColor(Palette.onContainer(getContext()));
            c.drawText(nick.isEmpty() ? "?" : nick.substring(0, 1).toUpperCase(java.util.Locale.ROOT),
                    cx, cy - (letter.ascent() + letter.descent()) / 2, letter);
        }
        c.restore();
    }
}
