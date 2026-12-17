package com.kiutstudio.temas;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Piezas con estilo One UI: tarjetas, botones píldora y hojas que salen desde abajo. */
final class Ui {
    static final int PAGE = 0xFFF2F2F4, CARD = 0xFFFFFFFF, INK = 0xFF17171A, SOFT = 0xFF75757D,
            BLUE = 0xFF0381FE, RED = 0xFFD93A3A, GRAY = 0xFFE9E9EC;

    static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    private static Typeface normal, strong;

    static Typeface font(Context c, boolean bold) {
        if (normal == null) {
            normal = Typeface.createFromAsset(c.getApplicationContext().getAssets(), "letra/fredoka.ttf");
            strong = Typeface.createFromAsset(c.getApplicationContext().getAssets(), "letra/fredoka_bold.ttf");
        }
        return bold ? strong : normal;
    }

    static GradientDrawable box(Context c, int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radius));
        return g;
    }

    static RippleDrawable ripple(Context c, int color, int radius) {
        return new RippleDrawable(ColorStateList.valueOf(0x22000000), box(c, color, radius), box(c, 0xFFFFFFFF, radius));
    }

    static TextView text(Context c, String s, int size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(font(c, bold));
        return t;
    }

    static TextView pill(Context c, String s, int fill, int ink, final Runnable action) {
        TextView t = text(c, s, 15, ink, true);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, 48));
        t.setPadding(dp(c, 12), dp(c, 6), dp(c, 12), dp(c, 6));
        t.setBackground(ripple(c, fill, 24));
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { action.run(); }
        });
        return t;
    }

    static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(box(c, CARD, 26));
        l.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
        return l;
    }

    /** Hoja inferior con título; lo que se agregue a body queda adentro. */
    static Dialog sheet(Activity a, String title, View body) {
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout l = card(a);
        TextView t = text(a, title, 19, INK, true);
        t.setPadding(dp(a, 8), dp(a, 4), dp(a, 8), dp(a, 12));
        l.addView(t);
        ScrollView s = new ScrollView(a);
        s.addView(body);
        l.addView(s, new LinearLayout.LayoutParams(-1, 0, 1));
        // Con peso 1 y alto automático, la lista se achica si no entra.
        ((LinearLayout.LayoutParams) s.getLayoutParams()).height = -2;
        LinearLayout frame = new LinearLayout(a);
        frame.setPadding(dp(a, 10), 0, dp(a, 10), dp(a, 10));
        frame.addView(l, new LinearLayout.LayoutParams(-1, -2));
        d.setContentView(frame);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        w.setGravity(Gravity.BOTTOM);
        w.setLayout(-1, -2);
        w.setWindowAnimations(android.R.style.Animation_InputMethod);
        d.show();
        return d;
    }

    /** Menú de opciones en hoja inferior. */
    static void menu(Activity a, String title, String[] names, final Runnable[] actions) {
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog[] d = new Dialog[1];
        for (int i = 0; i < names.length; i++) {
            final Runnable action = actions[i];
            TextView t = text(a, names[i], 16, names[i].startsWith("Desinstalar") ? RED : INK, false);
            t.setPadding(dp(a, 12), dp(a, 14), dp(a, 12), dp(a, 14));
            t.setBackground(ripple(a, CARD, 18));
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    d[0].dismiss();
                    action.run();
                }
            });
            body.addView(t, new LinearLayout.LayoutParams(-1, -2));
        }
        d[0] = sheet(a, title, body);
    }
}
