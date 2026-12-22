package com.superhub.manager.data;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;

/** Аватарка профиля: уменьшенная копия картинки в памяти приложения. */
public final class Avatars {
    private static final int SIZE = 512;

    private static File file(Context c) {
        return new File(c.getFilesDir(), "avatar_" + Integer.toHexString(Prefs.nick().toLowerCase(Locale.ROOT).hashCode()) + ".png");
    }

    public static Bitmap load(Context c) {
        File f = file(c);
        return f.exists() ? BitmapFactory.decodeFile(f.getPath()) : null;
    }

    public static void remove(Context c) {
        file(c).delete();
    }

    /** Вызывать не из UI-потока. */
    public static boolean save(Context c, Uri uri) throws IOException {
        Bitmap b;
        if (Build.VERSION.SDK_INT >= 28) {
            b = ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.getContentResolver(), uri), (d, info, s) -> {
                int max = Math.max(info.getSize().getWidth(), info.getSize().getHeight());
                d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                if (max > SIZE) {
                    d.setTargetSize(Math.max(1, info.getSize().getWidth() * SIZE / max),
                            Math.max(1, info.getSize().getHeight() * SIZE / max));
                }
            });
        } else {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream in = c.getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(in, null, o);
            }
            o.inSampleSize = Math.max(1, Math.max(o.outWidth, o.outHeight) / SIZE);
            o.inJustDecodeBounds = false;
            try (InputStream in = c.getContentResolver().openInputStream(uri)) {
                b = BitmapFactory.decodeStream(in, null, o);
            }
        }
        if (b == null) return false;
        try (OutputStream out = new FileOutputStream(file(c))) {
            return b.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }
}
