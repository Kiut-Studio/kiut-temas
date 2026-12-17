package com.kiutstudio.temas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import org.json.JSONObject;

/** Formas de las tarjetas según el estilo del tema: nube, gato o nota pegada. */
final class Cute {
    static String style(JSONObject theme) { return theme.optString("style"); }

    /** Lugar que ocupa arriba la forma (orejas, nubes, cinta), para no tapar el contenido. */
    static float top(Context c, String style, float h) {
        if (style.equals("nube")) return h * .22f;
        if (style.equals("gato")) return h * .13f;
        if (style.equals("nota")) return Ui.dp(c, 9);
        return 0;
    }

    static void card(Context c, Canvas cv, float w, float h, String style) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float d = c.getResources().getDisplayMetrics().density;
        if (style.equals("nube")) {
            p.setColor(0xF7FFFFFF);
            Path path = new Path();
            float low = h * .3f;
            path.addRoundRect(new RectF(w * .01f, low, w * .99f, h), (h - low) / 2, (h - low) / 2, Path.Direction.CW);
            path.addCircle(w * .31f, h * .39f, Math.min(w * .22f, h * .31f), Path.Direction.CW);
            path.addCircle(w * .62f, h * .37f, Math.min(w * .27f, h * .37f), Path.Direction.CW);
            cv.drawPath(path, p);
        } else if (style.equals("gato")) {
            float line = 3 * d, y = h * .15f, r = Math.min(34 * d, (h - y) / 2);
            Path ears = new Path();
            for (int side = 0; side < 2; side++) {
                float x = side == 0 ? w * .08f : w * .92f, to = side == 0 ? 1 : -1;
                ears.moveTo(x, y + r * .8f);
                ears.lineTo(x + to * w * .06f, line);
                ears.lineTo(x + to * w * .26f, y + line);
                ears.close();
            }
            RectF body = new RectF(line / 2, y, w - line / 2, h - line / 2);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeWidth(line);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xFFFFCF8F);
            cv.drawPath(ears, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFF8EC);
            cv.drawPath(ears, p);
            cv.drawRoundRect(body, r, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xFFFFCF8F);
            cv.drawRoundRect(body, r, r, p);
        } else if (style.equals("nota")) {
            float y = 7 * d, r = 18 * d, in = 6 * d;
            p.setColor(0xFFFFFAF5);
            cv.drawRoundRect(new RectF(0, y, w, h), r, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2 * d);
            p.setColor(0xFFFF9DB5);
            p.setPathEffect(new DashPathEffect(new float[]{7 * d, 5 * d}, 0));
            cv.drawRoundRect(new RectF(in, y + in, w - in, h - in), r - in / 2, r - in / 2, p);
            p.setPathEffect(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xD9FFC2D4);
            cv.save();
            cv.rotate(-4, w / 2, y);
            cv.drawRect(w / 2 - 30 * d, 0, w / 2 + 30 * d, y * 2, p);
            cv.restore();
        } else {
            p.setColor(0xEEFFFFFF);
            cv.drawRoundRect(new RectF(0, 0, w, h), 26 * d, 26 * d, p);
        }
    }

    static Drawable background(final Context c, final String style) {
        return new Drawable() {
            @Override public void draw(Canvas cv) {
                card(c, cv, getBounds().width(), getBounds().height(), style);
            }
            @Override public void setAlpha(int alpha) { }
            @Override public void setColorFilter(ColorFilter filter) { }
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };
    }
}
