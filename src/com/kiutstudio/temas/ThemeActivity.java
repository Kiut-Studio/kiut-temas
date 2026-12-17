package com.kiutstudio.temas;

import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.Settings;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;

/** Editor de temas. Cada cambio se guarda solo en el tema elegido. */
public class ThemeActivity extends Activity {
    private static final int PICK_BG = 2, PICK_DRAWING = 3, PICK_THEME = 4, PICK_FRAME = 5;
    private static final int[] BACKGROUNDS = {0xFFFFF0DA, 0xFFFFE9EC, 0xFF2E1F47, 0xFFFFF4EE, 0xFFFFEEF2, 0xFFFFDDE4, 0xFFE8F6EC,
            0xFFE5F1FF, 0xFFF1E9FF, 0xFFFFF6CC, 0xFF23284A};
    private static final int[] ACCENTS = {0xFFC83746, 0xFFE57C98, 0xFF468C5A, 0xFF4A7FD1,
            0xFF8D66C9, 0xFFE89A2C, 0xFF7A5548, 0xFFFFFFFF};
    private static final int[] TEXTS = {0xFF50302D, 0xFF222222, 0xFFFFFFFF, 0xFFC83746, 0xFF2F6B45};

    private Store store;
    private ScrollView scroll;
    private LinearLayout page, section;
    private final java.util.Map<String, Integer> scrolls = new java.util.HashMap<>();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.PAGE);
        scroll.setVerticalScrollBarEnabled(false);
        getWindow().setStatusBarColor(Ui.PAGE);
        getWindow().setNavigationBarColor(Ui.PAGE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | 0x10);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(12), dp(16), dp(32));
        scroll.addView(page);
        setContentView(scroll);
        draw();
        if (state == null) offer(getIntent());
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void draw() {
        int y = scroll.getScrollY();
        page.removeAllViews();
        TextView head = Ui.text(this, "Mis temas", 34, Ui.INK, false);
        head.setPadding(dp(8), dp(36), 0, dp(20));
        page.addView(head);
        section = page;
        JSONObject t = store.theme();

        FrameLayout preview = new FrameLayout(this);
        Wallpaper w = new Wallpaper(this);
        w.apply(t);
        preview.addView(w);
        LinearLayout sample = new LinearLayout(this);
        sample.setGravity(Gravity.CENTER);
        for (String d : new String[]{"frutilla", "dina_corre", "torta"}) {
            ImageView v = new ImageView(this);
            v.setImageBitmap(Art.icon(this, t, null, "dibujo:" + d, dp(60)));
            v.setPadding(dp(8), 0, dp(8), 0);
            sample.addView(v);
        }
        preview.addView(sample, new FrameLayout.LayoutParams(-1, dp(120), Gravity.TOP));
        page.addView(preview, new LinearLayout.LayoutParams(dp(200), dp(400)));
        ((LinearLayout.LayoutParams) preview.getLayoutParams()).gravity = Gravity.CENTER_HORIZONTAL;

        title("En tu inicio de siempre");
        label("Sin cambiar de launcher: poné el fondo y sumá widgets a juego.");
        buttons(new String[]{"🖼  Poner fondo", "➕  Widgets"}, new Runnable[]{
                new Runnable() { public void run() { wallpaperMenu(); } },
                new Runnable() { public void run() { widgetMenu(); } }});
        page.addView(Ui.pill(this, "❄  Fondo animado (nieve)", Ui.BLUE, 0xFFFFFFFF,
                new Runnable() { public void run() { liveWallpaper(); } }));
        section = page;

        boolean home = isHome();
        page.addView(Ui.pill(this, home ? "✓ Ya es tu pantalla de inicio (cambiar)" : "🏠 Usar como pantalla de inicio",
                home ? Ui.CARD : Ui.BLUE, home ? Ui.INK : 0xFFFFFFFF, new Runnable() { public void run() { chooseHome(); } }));

        TextView how = Ui.pill(this, "❓  ¿Cómo se usa?", Ui.CARD, Ui.INK,
                new Runnable() { public void run() { Tutorial.show(ThemeActivity.this); } });
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = dp(8);
        page.addView(how, hp);

        title("Tus temas (usando: " + store.current() + ")");
        themeCards();
        buttons(new String[]{"Duplicar", "Borrar"}, new Runnable[]{new Runnable() { public void run() { create(); } }, new Runnable() { public void run() { remove(); } }});
        LinearLayout share = new LinearLayout(this);
        share.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = dp(6);
        share.addView(Ui.pill(this, "📤  Compartir este tema", Ui.GRAY, Ui.INK,
                new Runnable() { public void run() { send(); } }), sp);
        share.addView(Ui.pill(this, "📥  Abrir un tema recibido", Ui.GRAY, Ui.INK,
                new Runnable() { public void run() { pick(PICK_THEME); } }), new LinearLayout.LayoutParams(sp));
        section.addView(share);

        title("Estilo de las formas");
        String style = Cute.style(t);
        buttons(new String[]{mark("Clásico", style.isEmpty()), mark("☁ Nubecitas", style.equals("nube"))},
                new Runnable[]{new Runnable() { public void run() { set("style", ""); } }, new Runnable() { public void run() { set("style", "nube"); } }});
        buttons(new String[]{mark("🐱 Gatito", style.equals("gato")), mark("🎀 Moños", style.equals("nota"))},
                new Runnable[]{new Runnable() { public void run() { set("style", "gato"); } }, new Runnable() { public void run() { set("style", "nota"); } }});

        title("Fondo");
        String bg = t.optString("bg");
        buttons(new String[]{mark("Nubes", bg.equals("nubes")), mark("Liso", bg.equals("color")), mark("Patrón", bg.equals("patron")), mark("Foto", bg.equals("foto"))},
                new Runnable[]{new Runnable() { public void run() { set("bg", "nubes"); } }, new Runnable() { public void run() { set("bg", "color"); } }, new Runnable() { public void run() { set("bg", "patron"); } }, new Runnable() { public void run() { pickPhoto(); } }});
        buttons(new String[]{mark("✨ Escena Nochebuena", bg.equals("nochebuena"))},
                new Runnable[]{new Runnable() { public void run() { set("bg", "nochebuena"); } }});
        buttons(new String[]{mark("🔮 Bola de nieve", bg.equals("globo")), mark("🐈 Gata y torta", bg.equals("gata"))},
                new Runnable[]{new Runnable() { public void run() { set("bg", "globo"); } }, new Runnable() { public void run() { set("bg", "gata"); } }});
        if (bg.equals("globo")) {
            label("Personaje de la izquierda");
            picker("globo1", t);
            label("Personaje de la derecha");
            picker("globo2", t);
        }
        colors(BACKGROUNDS, "color", t);
        if (bg.equals("patron")) {
            label("Dibujo que se repite");
            picker("pattern", t);
        }

        title("Mis dibujos");
        gallery();

        title("Marco de los íconos");
        String frame = t.optString("frame");
        buttons(new String[]{mark("Redondeado", frame.equals("redondo")), mark("Círculo", frame.equals("circulo")), mark("Sin marco", frame.equals("ninguno"))},
                new Runnable[]{new Runnable() { public void run() { set("frame", "redondo"); } }, new Runnable() { public void run() { set("frame", "circulo"); } }, new Runnable() { public void run() { set("frame", "ninguno"); } }});
        label("Bordes navideños");
        LinearLayout xmasRow = new LinearLayout(this);
        for (final String id : Bordes.IDS) {
            ImageView v = new ImageView(this);
            v.setImageBitmap(Art.asset(this, "bordes/" + id + ".webp"));
            v.setPadding(dp(6), dp(6), dp(6), dp(6));
            if (frame.equals(id)) v.setBackgroundColor(Ui.BLUE);
            v.setOnClickListener(new View.OnClickListener() {
                public void onClick(View x) { store.set("frameImage", ""); set("frame", id); }
            });
            xmasRow.addView(v, tile());
        }
        strip("xmas", xmasRow);
        colors(ACCENTS, "frameColor", t);
        label("O usá un dibujo como marco");
        picker("frameImage", t);

        title("Color de las letras");
        colors(TEXTS, "textColor", t);

        title("Adornos");
        boolean xmas = t.optBoolean("navidad");
        buttons(new String[]{mark("🎄 Navidad", xmas), mark("Ninguno", !xmas)},
                new Runnable[]{new Runnable() { public void run() { set("navidad", true); } }, new Runnable() { public void run() { set("navidad", false); } }});
        label("Adorno en la esquina de cada ícono");
        picker("sticker", t);

        title("Personaje del fondo");
        picker("mascot", t);
        label("Tamaño");
        slider(w, "size", 40, 160, t.optInt("size", 100));
        label("Altura (izquierda arriba, derecha abajo)");
        slider(w, "height", 35, 100, t.optInt("height", 85));

        widgets();

        page.addView(Ui.pill(this, "🔄  Buscar actualizaciones (tenés la " + version() + ")", Ui.CARD, Ui.INK,
                new Runnable() { public void run() { Updates.check(ThemeActivity.this, store, true); } }),
                new LinearLayout.LayoutParams(hp));

        TextView help = Ui.text(this, "Para cambiar el ícono de una app, mantenela apretada en el inicio.", 13, Ui.SOFT, false);
        help.setPadding(dp(12), dp(14), dp(12), dp(10));
        page.addView(help);
        page.addView(Ui.pill(this, "Listo", Ui.BLUE, 0xFFFFFFFF, new Runnable() { public void run() { finish(); } }));
        scroll.post(new Runnable() { public void run() { scroll.scrollTo(0, y); } });
    }

    private void wallpaperMenu() {
        Ui.menu(this, "Poner «" + store.current() + "» como fondo", new String[]{"Inicio y bloqueo", "Solo inicio", "Solo bloqueo"},
                new Runnable[]{new Runnable() { public void run() { applyWallpaper(3); } },
                        new Runnable() { public void run() { applyWallpaper(1); } },
                        new Runnable() { public void run() { applyWallpaper(2); } }});
    }

    /** where: 1 inicio, 2 bloqueo, 3 los dos. */
    private void applyWallpaper(final int where) {
        android.util.DisplayMetrics m = new android.util.DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(m);
        Wallpaper w = new Wallpaper(this);
        w.apply(store.theme());
        w.measure(View.MeasureSpec.makeMeasureSpec(m.widthPixels, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(m.heightPixels, View.MeasureSpec.EXACTLY));
        w.layout(0, 0, m.widthPixels, m.heightPixels);
        final android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(m.widthPixels, m.heightPixels,
                android.graphics.Bitmap.Config.ARGB_8888);
        w.draw(new android.graphics.Canvas(b));
        new Thread(new Runnable() {
            public void run() {
                String result = "Fondo puesto ✓";
                try {
                    android.app.WallpaperManager wm = android.app.WallpaperManager.getInstance(getApplicationContext());
                    // Elegir inicio o bloqueo existe desde Android 7 (no está en el android.jar usado).
                    android.app.WallpaperManager.class.getMethod("setBitmap", android.graphics.Bitmap.class,
                            android.graphics.Rect.class, boolean.class, int.class).invoke(wm, b, null, true, where);
                } catch (Exception e) { result = "El teléfono no dejó cambiar el fondo"; }
                final String done = result;
                runOnUiThread(new Runnable() {
                    public void run() { Toast.makeText(getApplicationContext(), done, Toast.LENGTH_LONG).show(); }
                });
            }
        }).start();
    }

    /** Abre la vista previa del sistema para poner el fondo con nieve que cae. */
    private void liveWallpaper() {
        try {
            startActivity(new Intent(android.app.WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                    .putExtra(android.app.WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                            new android.content.ComponentName(this, SnowWallpaper.class)));
        } catch (Exception e) {
            Toast.makeText(this, "Este teléfono no deja poner fondos animados", Toast.LENGTH_LONG).show();
        }
    }

    private void widgetMenu() {
        Runnable[] actions = new Runnable[HomeWidget.ALL.length];
        for (int i = 0; i < actions.length; i++) {
            final Class<?> type = HomeWidget.ALL[i];
            actions[i] = new Runnable() { public void run() { pin(type); } };
        }
        Ui.menu(this, "Agregar al inicio", HomeWidget.NAMES, actions);
    }

    private void pin(Class<?> type) {
        boolean asked = false;
        try {
            android.appwidget.AppWidgetManager m = android.appwidget.AppWidgetManager.getInstance(this);
            asked = (Boolean) android.appwidget.AppWidgetManager.class.getMethod("requestPinAppWidget",
                    android.content.ComponentName.class, Bundle.class, android.app.PendingIntent.class)
                    .invoke(m, new android.content.ComponentName(this, type), null, null);
        } catch (Exception e) { asked = false; }
        if (!asked) Toast.makeText(this, "Agregalo a mano: mantené apretado el inicio > Widgets > Kiut Temas",
                Toast.LENGTH_LONG).show();
    }

    @Override protected void onPause() {
        super.onPause();
        HomeWidget.refresh(getApplicationContext());
    }

    private boolean isHome() {
        ResolveInfo r = getPackageManager().resolveActivity(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY);
        return r != null && r.activityInfo.packageName.equals(getPackageName());
    }

    private void chooseHome() {
        try {
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Buscalo en Ajustes > Apps predeterminadas", Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onRestart() {
        super.onRestart();
        draw();
    }

    private void widgets() {
        title("Reloj");
        int style = store.number("clockStyle", 0);
        buttons(new String[]{mark("Clásico", style == 0), mark("Con dibujo", style == 1), mark("Tarjeta", style == 2)},
                new Runnable[]{new Runnable() { public void run() { store.put("clockStyle", 0); draw(); } },
                        new Runnable() { public void run() { store.put("clockStyle", 1); draw(); } },
                        new Runnable() { public void run() { store.put("clockStyle", 2); draw(); } }});

        title("Widgets del inicio (hasta 2)");
        final boolean count = store.on("countOn"), photo = store.on("frameOn");
        final boolean cal = store.on("calOn"), pet = store.on("petOn");
        buttons(new String[]{mark("Cuenta regresiva", count), mark("Marco de fotos", photo)}, new Runnable[]{
                new Runnable() { public void run() { toggle("countOn"); } },
                new Runnable() { public void run() { toggle("frameOn"); } }});
        buttons(new String[]{mark("Calendario", cal), mark("Mascota", pet)}, new Runnable[]{
                new Runnable() { public void run() { toggle("calOn"); } },
                new Runnable() { public void run() { toggle("petOn"); } }});
        if (count) {
            int month = store.number("countMonth", 11), day = store.number("countDay", 25);
            label("Faltan " + Widgets.daysTo(month, day) + " días para " + store.text("countName", "Navidad")
                    + " (" + day + "/" + (month + 1) + ", se repite cada año)");
            buttons(new String[]{"Cambiar nombre", "Cambiar fecha"}, new Runnable[]{
                    new Runnable() { public void run() { countName(); } },
                    new Runnable() { public void run() { countDate(); } }});
        }
        if (pet) {
            label("Elegir mascota");
            picker("pet", store.theme());
        }
        if (photo) {
            label("En el marco");
            buttons(new String[]{"Foto de la galería", "Un dibujo"}, new Runnable[]{
                    new Runnable() { public void run() { pick(PICK_FRAME); } },
                    new Runnable() { public void run() { frameDrawing(); } }});
        }
    }

    /** Más de dos no entran sin apretar las apps. */
    private void toggle(String key) {
        int used = 0;
        for (String k : new String[]{"countOn", "frameOn", "calOn", "petOn"}) if (store.on(k)) used++;
        if (!store.on(key) && used >= 2) {
            Toast.makeText(this, "Primero apagá otro widget", Toast.LENGTH_SHORT).show();
            return;
        }
        store.put(key, !store.on(key));
        draw();
    }

    private void countDate() {
        java.util.Calendar now = java.util.Calendar.getInstance();
        new android.app.DatePickerDialog(this, new android.app.DatePickerDialog.OnDateSetListener() {
            public void onDateSet(android.widget.DatePicker v, int year, int month, int day) {
                store.put("countMonth", month);
                store.put("countDay", day);
                draw();
            }
        }, now.get(java.util.Calendar.YEAR), store.number("countMonth", 11), store.number("countDay", 25)).show();
    }

    private void countName() {
        final EditText input = new EditText(this);
        input.setText(store.text("countName", "Navidad"));
        input.setSingleLine(true);
        input.setBackground(Ui.box(this, Ui.GRAY, 20));
        input.setPadding(dp(18), dp(14), dp(18), dp(14));
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.addView(input, new LinearLayout.LayoutParams(-1, -2));
        final Dialog[] d = new Dialog[1];
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(12);
        body.addView(Ui.pill(this, "Guardar", Ui.BLUE, 0xFFFFFFFF, new Runnable() {
            public void run() {
                String name = input.getText().toString().trim();
                if (name.isEmpty()) return;
                d[0].dismiss();
                store.put("countName", name);
                draw();
            }
        }), p);
        d[0] = Ui.sheet(this, "¿Para qué estás contando?", body);
    }

    private void frameDrawing() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog[] d = new Dialog[1];
        LinearLayout row = null;
        int n = 0;
        for (final String ref : Art.all(this)) {
            if (n % 4 == 0) {
                row = new LinearLayout(this);
                body.addView(row);
            }
            ImageView v = thumb(ref, false);
            v.setOnClickListener(new View.OnClickListener() {
                public void onClick(View x) {
                    d[0].dismiss();
                    store.put("frameSource", "dibujo:" + ref);
                    draw();
                }
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(72), 1);
            p.setMargins(dp(3), dp(3), dp(3), dp(3));
            row.addView(v, p);
            n++;
        }
        while (row != null && n++ % 4 != 0) row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        d[0] = Ui.sheet(this, "Dibujo del marco", body);
    }

    private void label(String s) {
        TextView t = Ui.text(this, s, 13, Ui.SOFT, false);
        t.setPadding(dp(4), dp(8), 0, dp(4));
        section.addView(t);
    }

    private ImageView thumb(String ref, boolean on) {
        ImageView v = new ImageView(this);
        v.setImageBitmap(Art.load(this, ref));
        v.setPadding(dp(8), dp(8), dp(8), dp(8));
        v.setBackground(Ui.box(this, on ? 0x330381FE : Ui.GRAY, 18));
        return v;
    }

    /** Fila que recuerda hasta dónde se había desplazado. */
    private void strip(final String key, LinearLayout row) {
        final HorizontalScrollView h = new HorizontalScrollView(this);
        h.setHorizontalScrollBarEnabled(false);
        h.addView(row);
        section.addView(h);
        final int at = scrolls.containsKey(key) ? scrolls.get(key) : 0;
        h.post(new Runnable() { public void run() { h.scrollTo(at, 0); } });
        h.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            public void onScrollChange(View v, int x, int y, int ox, int oy) { scrolls.put(key, x); }
        });
    }

    private LinearLayout.LayoutParams tile() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(72), dp(72));
        p.rightMargin = dp(6);
        return p;
    }

    private void picker(final String key, JSONObject t) {
        boolean isPet = key.equals("pet"); // la mascota siempre tiene un dibujo
        String chosen = t.optString(key, isPet ? "dina_corre" : key.equals("globo1") ? "sofi" : key.equals("globo2") ? "leandro" : "");
        LinearLayout row = new LinearLayout(this);
        TextView none = Ui.pill(this, "Ninguno", chosen.isEmpty() ? Ui.BLUE : Ui.GRAY,
                chosen.isEmpty() ? 0xFFFFFFFF : Ui.INK, new Runnable() { public void run() { set(key, ""); } });
        none.setTextSize(13);
        if (!isPet) row.addView(none, tile());
        for (final String ref : Art.all(this)) {
            ImageView v = thumb(ref, ref.equals(chosen));
            v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { set(key, ref); } });
            row.addView(v, tile());
        }
        strip(key, row);
    }

    private void gallery() {
        LinearLayout row = new LinearLayout(this);
        TextView add = Ui.pill(this, "＋\nSubir", Ui.BLUE, 0xFFFFFFFF, new Runnable() {
            public void run() { pick(PICK_DRAWING); }
        });
        add.setTextSize(13);
        row.addView(add, tile());
        for (final String ref : Art.all(this)) {
            if (!ref.startsWith("mio:")) continue;
            ImageView v = thumb(ref, false);
            v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { options(ref); } });
            row.addView(v, tile());
        }
        strip("mine", row);
    }

    private void options(final String ref) {
        Ui.menu(this, "Mi dibujo", new String[]{"Quitar el fondo de papel", "Borrar"}, new Runnable[]{
                new Runnable() { public void run() { clear(ref); } },
                new Runnable() { public void run() { Art.remove(ref); store.touch(); draw(); } }});
    }

    private void clear(String ref) {
        if (!Art.clearBackground(ref)) Toast.makeText(this, "No pude quitar el fondo", Toast.LENGTH_SHORT).show();
        store.touch();
        draw();
    }

    /** La vista previa cambia mientras se arrastra. */
    private void slider(final Wallpaper preview, final String key, final int min, int max, int value) {
        SeekBar bar = new SeekBar(this);
        bar.setMax(max - min);
        bar.setProgress(value - min);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean user) {
                if (!user) return;
                store.set(key, min + p);
                preview.apply(store.theme());
            }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { }
        });
        section.addView(bar, new LinearLayout.LayoutParams(-1, dp(40)));
    }

    private static String mark(String s, boolean on) { return on ? "✓ " + s : s; }

    private void set(String key, Object value) {
        store.set(key, value);
        draw();
    }

    /** Abre una tarjeta nueva; lo siguiente va adentro. */
    private void title(String s) {
        section = Ui.card(this);
        TextView t = Ui.text(this, s, 14, Ui.SOFT, true);
        t.setPadding(dp(4), 0, 0, dp(10));
        section.addView(t);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(12);
        page.addView(section, p);
    }

    /** Opciones como botones píldora; la elegida (con ✓) queda pintada. */
    private void buttons(String[] names, Runnable[] actions) {
        LinearLayout row = new LinearLayout(this);
        for (int i = 0; i < names.length; i++) {
            boolean on = names[i].startsWith("✓ ");
            String name = on ? names[i].substring(2) : names[i];
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
            p.setMargins(dp(3), 0, dp(3), dp(6));
            row.addView(Ui.pill(this, name, on ? Ui.BLUE : Ui.GRAY, on ? 0xFFFFFFFF : Ui.INK, actions[i]), p);
        }
        section.addView(row);
    }

    private GradientDrawable round(int fill, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(fill);
        g.setStroke(dp(2), stroke);
        return g;
    }

    private void colors(int[] values, String key, JSONObject t) {
        LinearLayout row = new LinearLayout(this);
        for (int color : values) {
            TextView v = new TextView(this);
            v.setBackground(round(color, 0xFF888888));
            v.setGravity(Gravity.CENTER);
            v.setTextSize(18);
            if (t.optInt(key) == color) {
                v.setText("✓");
                v.setTextColor(Art.light(color) ? 0xFF000000 : 0xFFFFFFFF);
            }
            v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { set(key, color); } });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(36), dp(36));
            p.setMargins(0, dp(4), dp(6), dp(4));
            row.addView(v, p);
        }
        HorizontalScrollView h = new HorizontalScrollView(this);
        h.addView(row);
        section.addView(h);
    }

    private String version() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (android.content.pm.PackageManager.NameNotFoundException e) { throw new IllegalStateException(e); }
    }

    private void themeCards() {
        LinearLayout row = new LinearLayout(this);
        JSONObject all = store.themes();
        for (final String name : store.names()) {
            JSONObject t = all.optJSONObject(name);
            boolean on = name.equals(store.current());
            FrameLayout mini = new FrameLayout(this);
            Wallpaper w = new Wallpaper(this);
            w.apply(t);
            mini.addView(w);
            ImageView icon = new ImageView(this);
            icon.setImageBitmap(Art.icon(this, t, null, "dibujo:frutilla", dp(34)));
            mini.addView(icon, new FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER));
            FrameLayout border = new FrameLayout(this);
            border.setPadding(dp(3), dp(3), dp(3), dp(3));
            border.setBackground(Ui.box(this, on ? Ui.BLUE : Ui.GRAY, 10));
            border.addView(mini);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.addView(border, new LinearLayout.LayoutParams(dp(92), dp(160)));
            TextView label = Ui.text(this, (on ? "✓ " : "") + name, 12, on ? Ui.BLUE : Ui.INK, on);
            label.setGravity(Gravity.CENTER);
            label.setMaxLines(2);
            card.addView(label, new LinearLayout.LayoutParams(dp(92), -2));
            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    store.select(name);
                    draw();
                }
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.rightMargin = dp(10);
            row.addView(card, p);
        }
        strip("themes", row);
    }

    private void create() {
        final EditText name = new EditText(this);
        name.setHint("Nombre del tema");
        name.setSingleLine(true);
        name.setBackground(Ui.box(this, Ui.GRAY, 20));
        name.setPadding(dp(18), dp(14), dp(18), dp(14));
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.addView(name, new LinearLayout.LayoutParams(-1, -2));
        final Dialog[] d = new Dialog[1];
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(12);
        body.addView(Ui.pill(this, "Duplicar", Ui.BLUE, 0xFFFFFFFF, new Runnable() {
            public void run() {
                String n = name.getText().toString().trim();
                if (n.isEmpty() || store.names().contains(n)) {
                    Toast.makeText(ThemeActivity.this, "Elegí un nombre que no exista", Toast.LENGTH_SHORT).show();
                    return;
                }
                d[0].dismiss();
                store.duplicate(n);
                draw();
            }
        }), p);
        d[0] = Ui.sheet(this, "Duplicar «" + store.current() + "»", body);
    }

    private void remove() {
        if (store.names().size() < 2) {
            Toast.makeText(this, "Es tu único tema", Toast.LENGTH_SHORT).show();
            return;
        }
        Ui.menu(this, "¿Borrar «" + store.current() + "»?", new String[]{"Borrar", "Cancelar"},
                new Runnable[]{
                        new Runnable() { public void run() { store.delete(); draw(); } },
                        new Runnable() { public void run() { } }});
    }

    private void send() {
        try {
            Uri uri = ShareProvider.uri(Pack.export(this, store.current(), store.theme()));
            Intent i = new Intent(Intent.ACTION_SEND).setType("application/octet-stream")
                    .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            i.setClipData(ClipData.newRawUri("tema", uri));
            startActivity(Intent.createChooser(i, "Compartir tema"));
        } catch (IOException | JSONException | RuntimeException e) {
            Toast.makeText(this, "No pude preparar el tema", Toast.LENGTH_SHORT).show();
        }
    }

    /** Si abrieron un archivo con la app, preguntar antes de agregarlo. */
    private void offer(Intent i) {
        final Uri uri = i.getData();
        if (!Intent.ACTION_VIEW.equals(i.getAction()) || uri == null || !"content".equals(uri.getScheme())) return;
        Ui.menu(this, "¿Agregar este tema?", new String[]{"Agregar", "Cancelar"}, new Runnable[]{
                new Runnable() { public void run() { receive(uri); } },
                new Runnable() { public void run() { } }});
    }

    private void receive(Uri uri) {
        try {
            final String before = store.current();
            String name = Pack.load(this, uri, store);
            store.touch();
            draw();
            Ui.menu(this, "Se agregó «" + name + "». Tus otros temas siguen guardados.",
                    new String[]{"Usar el nuevo", "Quedarme con «" + before + "»"}, new Runnable[]{
                            new Runnable() { public void run() { } },
                            new Runnable() { public void run() { store.select(before); draw(); } }});
        } catch (IOException | JSONException | RuntimeException e) {
            Toast.makeText(this, "Ese archivo no es un tema de Kiut", Toast.LENGTH_LONG).show();
        }
    }

    private void pickPhoto() { pick(PICK_BG); }

    private void pick(int request) {
        try {
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType(request == PICK_THEME ? "*/*" : "image/*"), request);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No encontré la galería", Toast.LENGTH_SHORT).show();
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        if (result != RESULT_OK || data == null) return;
        if (request == PICK_THEME) {
            receive(data.getData());
            return;
        }
        String made = request == PICK_DRAWING ? Art.addDrawing(this, data.getData())
                : Art.importPhoto(this, data.getData(), 1600);
        if (request == PICK_FRAME && made != null) {
            store.put("frameSource", "foto:" + made);
            draw();
            return;
        }
        if (made == null) {
            Toast.makeText(this, "No pude leer esa imagen", Toast.LENGTH_SHORT).show();
        } else if (request == PICK_DRAWING) {
            store.touch();
            draw();
            options(made);
        } else {
            store.set("photo", made);
            android.graphics.Bitmap picked = android.graphics.BitmapFactory.decodeFile(made);
            if (picked != null) store.set("frameColor", Art.accent(picked)); // combina con la foto
            set("bg", "foto");
        }
    }
}
