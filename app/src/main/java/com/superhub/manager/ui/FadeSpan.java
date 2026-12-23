package com.superhub.manager.ui;

import android.text.TextPaint;
import android.text.style.CharacterStyle;
import android.text.style.UpdateAppearance;

/** Плавное проявление новой строки консоли. */
final class FadeSpan extends CharacterStyle implements UpdateAppearance {
    float alpha;

    @Override
    public void updateDrawState(TextPaint paint) {
        paint.setAlpha((int) (255 * alpha));
    }
}
