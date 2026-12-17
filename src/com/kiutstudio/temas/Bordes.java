package com.kiutstudio.temas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

/** Bordes navideños de los íconos, dibujados en assets/bordes. */
final class Bordes {
    static final String[] IDS = {"baston", "luces", "acebo", "nieve", "regalo", "estrellas", "cascabeles",
            "bolitas", "pino", "galleta", "bufanda", "medias", "velas", "copos", "muerdago"};

    static boolean has(String id) { return java.util.Arrays.asList(IDS).contains(id); }

    static void draw(Context c, Canvas cv, String id, float s) {
        Bitmap frame = Art.asset(c, "bordes/" + id + ".webp");
        if (frame != null) cv.drawBitmap(frame, null, new RectF(0, 0, s, s), new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
    }
}
