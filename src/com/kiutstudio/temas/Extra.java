package com.kiutstudio.temas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;
import android.widget.TextClock;
import android.widget.LinearLayout;
import android.view.Gravity;
import org.json.JSONObject;
import java.util.Calendar;
import java.util.Locale;

/** Calendario, mascota y relojes kiut. */
final class Extra {
    static View calendar(final Context c, final JSONObject theme) {
        return new View(c) {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override protected void onDraw(Canvas cv) {
                float w = getWidth(), h = getHeight(), pad = Ui.dp(c, 8);
                String style = Cute.style(theme);
                Cute.card(c, cv, w, h, style);
                float over = Cute.top(c, style, h);
                cv.save();
                cv.translate(0, over);
                h -= over;
                Calendar day = Calendar.getInstance();
                int today = day.get(Calendar.DAY_OF_MONTH), days = day.getActualMaximum(Calendar.DAY_OF_MONTH);
                String month = day.getDisplayName(Calendar.MONTH, Calendar.LONG, new Locale("es"));
                day.set(Calendar.DAY_OF_MONTH, 1);
                int first = (day.get(Calendar.DAY_OF_WEEK) + 5) % 7; // la semana empieza el lunes
                float cell = (w - pad * 2) / 7, row = (h - pad * 2) / 8;
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(Math.min(row, cell) * .82f);
                p.setTypeface(Ui.font(c, true));
                p.setColor(theme.optInt("frameColor", 0xFFC83746));
                cv.drawText(month, w / 2, pad + row * .8f, p);
                p.setColor(Ui.SOFT);
                for (int i = 0; i < 7; i++)
                    cv.drawText("LMMJVSD".substring(i, i + 1), pad + cell * (i + .5f), pad + row * 1.8f, p);
                p.setTypeface(Ui.font(c, false));
                for (int d = 1; d <= days; d++) {
                    int n = first + d - 1;
                    float x = pad + cell * (n % 7 + .5f), y = pad + row * (n / 7 + 2.8f);
                    if (d == today) {
                        p.setColor(theme.optInt("frameColor", 0xFFC83746));
                        cv.drawCircle(x, y - p.getTextSize() * .35f, Math.min(row, cell) * .55f, p);
                        p.setColor(0xFFFFFFFF);
                    } else p.setColor(Ui.INK);
                    cv.drawText(String.valueOf(d), x, y, p);
                }
                cv.restore();
            }
        };
    }

    /** Dina (o el personaje del tema): al tocarla salta y dice algo. */
    static View pet(final Context c, JSONObject theme) {
        Bitmap chosen = Art.load(c, theme.optString("pet", "dina_corre"));
        final Bitmap b = chosen != null ? chosen : Art.load(c, "dina_corre");
        final String[] says = {"¡miau!", "♥", "prrr…", "¿hay torta?", "¡hola!"};
        return new View(c) {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            private int taps;
            private final Runnable hush = new Runnable() {
                public void run() {
                    taps = -taps;
                    invalidate();
                }
            };

            @Override public boolean performClick() {
                super.performClick();
                removeCallbacks(hush);
                taps = Math.abs(taps) + 1;
                invalidate();
                animate().translationY(-Ui.dp(c, 16)).setDuration(130).withEndAction(new Runnable() {
                    public void run() { animate().translationY(0).setDuration(200).start(); }
                }).start();
                postDelayed(hush, 1600);
                return true;
            }

            @Override protected void onDraw(Canvas cv) {
                float w = getWidth(), h = getHeight(), top = Ui.dp(c, 26);
                String style = Cute.style(theme);
                Cute.card(c, cv, w, h, style);
                top = Math.max(top, Cute.top(c, style, h) + Ui.dp(c, 8));
                Art.fit(cv, b, new RectF(Ui.dp(c, 10), top, w - Ui.dp(c, 10), h - Ui.dp(c, 8)), p);
                if (taps > 0) {
                    p.setColor(Ui.INK);
                    p.setTextAlign(Paint.Align.CENTER);
                    p.setTextSize(Ui.dp(c, 15));
                    p.setTypeface(Ui.font(c, true));
                    cv.drawText(says[(taps - 1) % says.length], w / 2, Ui.dp(c, 21), p);
                }
            }
        };
    }

    /** Reloj con personaje o en tarjeta; reemplaza al reloj grande. */
    static View clock(Context c, JSONObject theme, boolean withCharacter) {
        LinearLayout card = new LinearLayout(c);
        card.setGravity(Gravity.CENTER);
        String style = Cute.style(theme);
        card.setBackground(Cute.background(c, style));
        int side = style.equals("nube") ? 34 : 20;
        card.setPadding(Ui.dp(c, side), Ui.dp(c, style.equals("nube") ? 32 : style.isEmpty() ? 8 : 18),
                Ui.dp(c, side), Ui.dp(c, style.equals("nube") ? 12 : 10));
        if (withCharacter) {
            Bitmap b = Art.load(c, theme.optString("mascot"));
            if (b == null) b = Art.load(c, "sofi");
            android.widget.ImageView face = new android.widget.ImageView(c);
            face.setImageBitmap(b);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Ui.dp(c, 76), Ui.dp(c, 76));
            p.rightMargin = Ui.dp(c, 16);
            card.addView(face, p);
        }
        LinearLayout text = new LinearLayout(c);
        text.setOrientation(LinearLayout.VERTICAL);
        text.setGravity(Gravity.CENTER);
        text.addView(time(c, "H:mm", "h:mm", 46, theme.optInt("frameColor", 0xFFC83746)));
        text.addView(time(c, "EEEE d 'de' MMMM", "EEEE d 'de' MMMM", 14, Ui.INK));
        card.addView(text);
        return card;
    }

    private static TextClock time(Context c, String h24, String h12, int size, int color) {
        TextClock t = new TextClock(c);
        t.setFormat24Hour(h24);
        t.setFormat12Hour(h12);
        t.setTextSize(size);
        t.setTypeface(Ui.font(c, size > 30));
        // Blanco sobre tarjeta blanca no se vería.
        t.setTextColor(color == 0xFFFFFFFF ? Ui.INK : color);
        t.setGravity(Gravity.CENTER);
        return t;
    }
}
