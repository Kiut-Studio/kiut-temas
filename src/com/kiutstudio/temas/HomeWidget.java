package com.kiutstudio.temas;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;
import org.json.JSONObject;

/** Widgets de Android: sirven en el inicio del teléfono, sin cambiar de launcher. */
public abstract class HomeWidget extends AppWidgetProvider {
    public static final class Pet extends HomeWidget { }
    public static final class Count extends HomeWidget { }
    public static final class Cal extends HomeWidget { }
    public static final class Photo extends HomeWidget { }
    public static final class Clock extends HomeWidget { }

    static final Class<?>[] ALL = {Pet.class, Count.class, Clock.class, Cal.class, Photo.class};
    static final String[] NAMES = {"Mascota", "Cuenta regresiva", "Reloj", "Calendario", "Marco de fotos"};
    private static final String POKE = "com.kiutstudio.temas.POKE";

    @Override public void onReceive(Context c, Intent i) {
        if (POKE.equals(i.getAction())) {
            Store store = new Store(c);
            store.put("pokes", store.number("pokes", 0) + 1);
            refresh(c);
        } else super.onReceive(c, i);
    }

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) draw(c, m, id, getClass());
    }

    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle options) {
        draw(c, m, id, getClass());
    }

    /** Vuelve a dibujar todos los widgets puestos, con el tema actual. */
    static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (Class<?> type : ALL)
            for (int id : m.getAppWidgetIds(new ComponentName(c, type))) draw(c, m, id, type);
    }

    private static void draw(Context c, AppWidgetManager m, int id, Class<?> type) {
        Store store = new Store(c);
        JSONObject theme = store.theme();
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, ThemeActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (type == Clock.class) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.w_clock);
            Bitmap face = Art.load(c, theme.optString("mascot"));
            if (face == null) face = Art.load(c, "sofi");
            v.setImageViewBitmap(R.id.face, small(face, 300));
            String style = Cute.style(theme);
            float d = c.getResources().getDisplayMetrics().density;
            Bundle size = m.getAppWidgetOptions(id);
            int cw = Math.max(250, size.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0));
            int ch = Math.max(80, size.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0));
            float shrink = Math.min(1f, 600f / (cw * d));
            Bitmap back = Bitmap.createBitmap(Math.round(cw * d * shrink), Math.round(ch * d * shrink), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(back);
            canvas.scale(shrink, shrink);
            Cute.card(c, canvas, cw * d, ch * d, style);
            v.setImageViewBitmap(R.id.back, back);
            v.setViewPadding(R.id.content, Ui.dp(c, 8), Math.round(Cute.top(c, style, ch * d)) + Ui.dp(c, 4), Ui.dp(c, 8), Ui.dp(c, 4));
            int color = theme.optInt("frameColor", 0xFFC83746);
            v.setTextColor(R.id.time, color == 0xFFFFFFFF ? Ui.INK : color);
            v.setOnClickPendingIntent(R.id.card, open);
            m.updateAppWidget(id, v);
            return;
        }
        Bundle o = m.getAppWidgetOptions(id);
        int wide = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
        int tall = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
        float density = c.getResources().getDisplayMetrics().density;
        if (wide <= 0) wide = 160;
        if (tall <= 0) tall = 160;
        int w = Math.round(wide * density), h = Math.round(tall * density);
        View view = type == Pet.class ? Extra.pet(c, theme) : type == Cal.class ? Extra.calendar(c, theme)
                : type == Count.class ? Widgets.countdown(c, store) : Widgets.frame(c, store, theme);
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, w, h);
        // Los widgets no admiten imágenes grandes: se achica al dibujar.
        float k = Math.min(1f, 600f / Math.max(w, h));
        Bitmap b = Bitmap.createBitmap(Math.round(w * k), Math.round(h * k), Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        cv.scale(k, k);
        view.draw(cv);
        int pokes = store.number("pokes", 0);
        if (type == Pet.class && pokes > 0) {
            String[] says = {"¡miau!", "♥", "prrr…", "¿hay torta?", "¡hola!"};
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(Ui.INK);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(Ui.dp(c, 15));
            p.setTypeface(Ui.font(c, true));
            cv.drawText(says[(pokes - 1) % says.length], w / 2f, Ui.dp(c, 21), p);
        }
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.w_picture);
        v.setImageViewBitmap(R.id.picture, b);
        v.setOnClickPendingIntent(R.id.picture, type != Pet.class ? open : PendingIntent.getBroadcast(c, 1,
                new Intent(c, Pet.class).setAction(POKE), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        m.updateAppWidget(id, v);
    }

    private static Bitmap small(Bitmap b, int side) {
        float k = Math.min(1f, (float) side / Math.max(b.getWidth(), b.getHeight()));
        return k == 1f ? b : Bitmap.createScaledBitmap(b, Math.round(b.getWidth() * k), Math.round(b.getHeight() * k), true);
    }
}
