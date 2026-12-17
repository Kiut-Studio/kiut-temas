package com.kiutstudio.temas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import org.json.JSONObject;
import java.util.Random;

/** Fondo del tema: color, nubes o foto, con personaje y adornos. */
final class Wallpaper extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private JSONObject theme = new JSONObject();
    private Bitmap photo, clouds, mascot, pattern;

    Wallpaper(Context c) { super(c); }

    void apply(JSONObject t) {
        theme = t;
        String bg = t.optString("bg");
        photo = bg.equals("foto") ? BitmapFactory.decodeFile(t.optString("photo")) : null;
        if (java.util.Arrays.asList("nochebuena", "nubecitas", "gatito", "monos", "globo", "gata").contains(bg))
            photo = Art.asset(getContext(), "fondos/" + bg + ".webp");
        clouds = bg.equals("nubes") ? Art.load(getContext(), "nubes") : null;
        pattern = bg.equals("patron") ? Art.load(getContext(), t.optString("pattern", "frutilla")) : null;
        String m = t.optString("mascot");
        mascot = Art.load(getContext(), m);
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        c.drawColor(theme.optInt("color", 0xFFFFF4EE));
        if (photo != null) {
            float k = Math.max((float) w / photo.getWidth(), (float) h / photo.getHeight());
            float pw = photo.getWidth() * k, ph = photo.getHeight() * k;
            c.drawBitmap(photo, null, new RectF((w - pw) / 2, (h - ph) / 2, (w + pw) / 2, (h + ph) / 2), p);
        }
        if (clouds != null) {
            float k = w * .66f / clouds.getWidth();
            c.save();
            c.scale(k, k);
            Paint tile = new Paint(Paint.FILTER_BITMAP_FLAG);
            tile.setShader(new BitmapShader(clouds, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
            tile.setAlpha(90);
            c.drawRect(0, 0, w / k, h / k, tile);
            c.restore();
        }
        if (pattern != null) {
            // Dibujo repetido en filas alternadas, suave para que se lean las letras.
            float side = w * .13f, gap = w * .25f;
            p.setAlpha(70);
            for (int row = 0; row * gap < h; row++)
                for (float x = (row % 2) * gap / 2; x < w; x += gap)
                    Art.fit(c, pattern, new RectF(x, row * gap + side * .3f, x + side, row * gap + side * 1.3f), p);
            p.setAlpha(255);
        }
        // La bola de nieve y la gata ya traen sus personajes y adornos.
        if (bg().equals("globo") || bg().equals("gata")) return;
        if (mascot != null) {
            float zoom = theme.optInt("size", 100) / 100f;
            float k = zoom * Math.min(w * .6f / mascot.getWidth(), h * .26f / mascot.getHeight());
            float mw = mascot.getWidth() * k, mh = mascot.getHeight() * k;
            float bottom = h * theme.optInt("height", 85) / 100f;
            c.drawBitmap(mascot, null, new RectF((w - mw) / 2, bottom - mh, (w + mw) / 2, bottom), p);
        }
        if (theme.optBoolean("navidad")) christmas(c, w, h);
    }

    private String bg() { return theme.optString("bg"); }

    private void christmas(Canvas c, int w, int h) {
        Random r = new Random(4);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        for (int i = 0; i < 90; i++)
            c.drawCircle(r.nextInt(w + 1), r.nextInt(h + 1), w * (.004f + r.nextFloat() * .006f), p);
        float span = w / 3f, sag = w * .045f, y0 = w * .015f;
        Path wire = new Path();
        wire.moveTo(0, y0);
        for (int i = 0; i < 3; i++) wire.quadTo(i * span + span / 2, y0 + sag * 2, (i + 1) * span, y0);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w * .007f);
        p.setColor(0xFF3C6E46);
        c.drawPath(wire, p);
        p.setStyle(Paint.Style.FILL);
        int[] colors = {0xFFE04650, 0xFFFFC83C, 0xFF50A064};
        for (int i = 0; i < 15; i++) {
            float t = (i % 5 + .5f) / 5, x = (i / 5) * span + t * span, y = y0 + 4 * sag * t * (1 - t);
            p.setColor(colors[i % 3]);
            c.drawOval(new RectF(x - w * .012f, y, x + w * .012f, y + w * .032f), p);
        }
    }
}
