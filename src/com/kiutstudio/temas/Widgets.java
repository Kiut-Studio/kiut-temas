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
        String name = store.text("countName", "Navidad");
        int days = daysTo(store.number("countMonth", Calendar.DECEMBER), store.number("countDay", 25));
        LinearLayout card = Ui.card(c);
        card.setBackground(Ui.box(c, 0xEEFFFFFF, 26));
        card.setGravity(Gravity.CENTER);
        card.setPadding(Ui.dp(c, 8), Ui.dp(c, 6), Ui.dp(c, 8), Ui.dp(c, 6));
        line(card, Ui.text(c, days == 0 ? "¡Hoy!" : String.valueOf(days), 38, 0xFFC83746, true));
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
                RectF box = new RectF(0, 0, w, h);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xEEFFFFFF);
                cv.drawRoundRect(box, r, r, p);
                if (b != null && photo) {
                    cv.save();
                    Path clip = new Path();
                    clip.addRoundRect(box, r, r, Path.Direction.CW);
                    cv.clipPath(clip);
                    float k = Math.max(w / b.getWidth(), h / b.getHeight());
                    float bw = b.getWidth() * k / 2, bh = b.getHeight() * k / 2;
                    cv.drawBitmap(b, null, new RectF(w / 2 - bw, h / 2 - bh, w / 2 + bw, h / 2 + bh), p);
                    cv.restore();
                } else if (b != null) {
                    Art.fit(cv, b, new RectF(r / 3, r / 3, w - r / 3, h - r / 3), p);
                }
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Ui.dp(c, 3));
                p.setColor(theme.optInt("frameColor", 0xFFC83746));
                float in = Ui.dp(c, 2);
                cv.drawRoundRect(new RectF(in, in, w - in, h - in), r, r, p);
            }
        };
    }
}
