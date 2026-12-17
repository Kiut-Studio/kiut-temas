package com.kiutstudio.temas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;
import java.util.Calendar;

/** Widgets propios del inicio: cuenta regresiva y marco de fotos. */
final class Widgets {
    /** Días hasta el próximo día/mes (mes de 0 a 11). La fecha se repite cada año. */
    static int daysTo(int month, int day) {
        Calendar today = noon(Calendar.getInstance());
        Calendar next = noon(Calendar.getInstance());
        next.set(today.get(Calendar.YEAR), month, day);
        if (next.before(today)) next.set(today.get(Calendar.YEAR) + 1, month, day);
        return (int) Math.round((next.getTimeInMillis() - today.getTimeInMillis()) / 86400000.0);
    }

    private static Calendar noon(Calendar c) {
        c.set(Calendar.HOUR_OF_DAY, 12);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    static View countdown(Context c, Store store) {
        JSONObject theme = store.theme();
        String style = Cute.style(theme);
        String name = store.text("countName", "Navidad");
        int days = daysTo(store.number("countMonth", Calendar.DECEMBER), store.number("countDay", 25));
        LinearLayout card = Ui.card(c);
        card.setBackground(Cute.background(c, style));
        card.setGravity(Gravity.CENTER);
        int over = style.equals("nube") ? 30 : style.equals("gato") ? 20 : style.equals("nota") ? 14 : 6;
        card.setPadding(Ui.dp(c, 8), Ui.dp(c, over), Ui.dp(c, 8), Ui.dp(c, 6));
        line(card, Ui.text(c, days == 0 ? "¡Hoy!" : String.valueOf(days), 38, style.isEmpty() ? 0xFFC83746 : theme.optInt("frameColor", 0xFFC83746), true));
        String below = days == 0 ? "es " + name + " 🎉" : (days == 1 ? "día para " : "días para ") + name;
        TextView t = Ui.text(c, below, 13, Ui.INK, false);
        t.setMaxLines(2);
        line(card, t);
        return card;
    }

    private static void line(LinearLayout card, TextView t) {
        t.setGravity(Gravity.CENTER);
        card.addView(t, new LinearLayout.LayoutParams(-1, -2));
    }

    static View frame(final Context c, Store store, final JSONObject theme) {
        String source = store.text("frameSource", "dibujo:sofi");
        final boolean photo = source.startsWith("foto:");
        final Bitmap b = photo ? BitmapFactory.decodeFile(source.substring(5)) : Art.load(c, source.substring(7));
        return new View(c) {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

            @Override protected void onDraw(Canvas cv) {
                float w = getWidth(), h = getHeight(), r = Ui.dp(c, 26);
                String style = Cute.style(theme);
                Cute.card(c, cv, w, h, style);
                RectF box = new RectF(0, 0, w, h);
                if (!style.isEmpty()) { // la foto va adentro de la forma
                    box = new RectF(Ui.dp(c, 12), Cute.top(c, style, h) + Ui.dp(c, 10), w - Ui.dp(c, 12), h - Ui.dp(c, 10));
                    r = Ui.dp(c, 16);
                }
                p.setStyle(Paint.Style.FILL);
                if (b != null && photo) {
                    cv.save();
                    Path clip = new Path();
                    clip.addRoundRect(box, r, r, Path.Direction.CW);
                    cv.clipPath(clip);
                    float k = Math.max(w / b.getWidth(), h / b.getHeight());
                    float bw = b.getWidth() * k / 2, bh = b.getHeight() * k / 2;
                    float x = box.centerX(), y = box.centerY();
                    k = Math.max(box.width() / b.getWidth(), box.height() / b.getHeight());
                    bw = b.getWidth() * k / 2;
                    bh = b.getHeight() * k / 2;
                    cv.drawBitmap(b, null, new RectF(x - bw, y - bh, x + bw, y + bh), p);
                    cv.restore();
                } else if (b != null) {
                    Art.fit(cv, b, new RectF(box.left + r / 3, box.top + r / 3, box.right - r / 3, box.bottom - r / 3), p);
                }
                if (!style.isEmpty()) return;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Ui.dp(c, 3));
                p.setColor(theme.optInt("frameColor", 0xFFC83746));
                float in = Ui.dp(c, 2);
                cv.drawRoundRect(new RectF(in, in, w - in, h - in), r, r, p);
            }
        };
    }
}
