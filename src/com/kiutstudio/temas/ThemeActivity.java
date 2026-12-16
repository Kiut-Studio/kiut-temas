package com.kiutstudio.temas;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.Settings;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONObject;

/** Editor de temas. Cada cambio se guarda solo en el tema elegido. */
public class ThemeActivity extends Activity {
    private static final int PICK_BG = 2;
    private static final int[] BACKGROUNDS = {0xFFFFF4EE, 0xFFFFEEF2, 0xFFFFDDE4, 0xFFE8F6EC,
            0xFFE5F1FF, 0xFFF1E9FF, 0xFFFFF6CC, 0xFF23284A};
    private static final int[] ACCENTS = {0xFFC83746, 0xFFE57C98, 0xFF468C5A, 0xFF4A7FD1,
            0xFF8D66C9, 0xFFE89A2C, 0xFF7A5548, 0xFFFFFFFF};
    private static final int[] TEXTS = {0xFF50302D, 0xFF222222, 0xFFFFFFFF, 0xFFC83746, 0xFF2F6B45};

    private Store store;
    private ScrollView scroll;
    private LinearLayout page;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        scroll = new ScrollView(this);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(12), dp(16), dp(32));
        scroll.addView(page);
        setContentView(scroll);
        draw();
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void draw() {
        int y = scroll.getScrollY();
        page.removeAllViews();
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

        boolean home = isHome();
        page.addView(button(home ? "✓ Ya es tu pantalla de inicio (cambiar)" : "🏠 Usar como pantalla de inicio",
                new Runnable() { public void run() { chooseHome(); } }));

        title("Tema: " + store.current());
        buttons(new String[]{"Cambiar", "Nuevo", "Borrar"}, new Runnable[]{new Runnable() { public void run() { choose(); } }, new Runnable() { public void run() { create(); } }, new Runnable() { public void run() { remove(); } }});

        title("Fondo");
        String bg = t.optString("bg");
        buttons(new String[]{mark("Nubes", bg.equals("nubes")), mark("Liso", bg.equals("color")), mark("Foto", bg.equals("foto"))},
                new Runnable[]{new Runnable() { public void run() { set("bg", "nubes"); } }, new Runnable() { public void run() { set("bg", "color"); } }, new Runnable() { public void run() { pickPhoto(); } }});
        colors(BACKGROUNDS, "color", t);

        title("Marco de los íconos");
        String frame = t.optString("frame");
        buttons(new String[]{mark("Redondeado", frame.equals("redondo")), mark("Círculo", frame.equals("circulo")), mark("Sin marco", frame.equals("ninguno"))},
                new Runnable[]{new Runnable() { public void run() { set("frame", "redondo"); } }, new Runnable() { public void run() { set("frame", "circulo"); } }, new Runnable() { public void run() { set("frame", "ninguno"); } }});
        colors(ACCENTS, "frameColor", t);

        title("Color de las letras");
        colors(TEXTS, "textColor", t);

        title("Adornos");
        boolean xmas = t.optBoolean("navidad");
        buttons(new String[]{mark("🎄 Navidad", xmas), mark("Ninguno", !xmas)},
                new Runnable[]{new Runnable() { public void run() { set("navidad", true); } }, new Runnable() { public void run() { set("navidad", false); } }});

        title("Dibujo del fondo");
        LinearLayout row = new LinearLayout(this);
        String mascot = t.optString("mascot");
        Button none = button(mark("Ninguno", mascot.isEmpty()), new Runnable() { public void run() { set("mascot", ""); } });
        row.addView(none);
        for (String d : Art.DRAWINGS) {
            ImageView v = new ImageView(this);
            v.setImageBitmap(Art.drawing(this, d));
            v.setPadding(dp(6), dp(6), dp(6), dp(6));
            if (d.equals(mascot)) v.setBackground(round(0x33C83746, 0xFFC83746));
            v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { set("mascot", d); } });
            row.addView(v, dp(72), dp(72));
        }
        HorizontalScrollView h = new HorizontalScrollView(this);
        h.addView(row);
        page.addView(h);

        TextView help = new TextView(this);
        help.setText("\nPara cambiar el ícono de una app, mantenela apretada en el inicio.");
        page.addView(help);
        page.addView(button("Listo", new Runnable() { public void run() { finish(); } }));
        scroll.post(new Runnable() { public void run() { scroll.scrollTo(0, y); } });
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

    private static String mark(String s, boolean on) { return on ? "✓ " + s : s; }

    private void set(String key, Object value) {
        store.set(key, value);
        draw();
    }

    private void title(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(18);
        t.setPadding(0, dp(18), 0, dp(6));
        page.addView(t);
    }

    private Button button(String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { action.run(); } });
        return b;
    }

    private void buttons(String[] names, Runnable[] actions) {
        LinearLayout row = new LinearLayout(this);
        for (int i = 0; i < names.length; i++)
            row.addView(button(names[i], actions[i]), new LinearLayout.LayoutParams(0, -2, 1));
        page.addView(row);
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
        page.addView(h);
    }

    private void choose() {
        String[] names = store.names().toArray(new String[0]);
        new AlertDialog.Builder(this).setTitle("Mis temas").setItems(names, new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int i) {
            store.select(names[i]);
            draw();
        } }).show();
    }

    private void create() {
        EditText name = new EditText(this);
        name.setHint("Nombre del tema");
        name.setSingleLine(true);
        new AlertDialog.Builder(this).setTitle("Nuevo tema (copia del actual)").setView(name)
                .setPositiveButton("Crear", new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int w) {
                    String n = name.getText().toString().trim();
                    if (n.isEmpty() || store.names().contains(n)) {
                        Toast.makeText(ThemeActivity.this, "Elegí un nombre que no exista", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    store.duplicate(n);
                    draw();
                } }).setNegativeButton("Cancelar", null).show();
    }

    private void remove() {
        if (store.names().size() < 2) {
            Toast.makeText(this, "Es tu único tema", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this).setTitle("¿Borrar «" + store.current() + "»?")
                .setPositiveButton("Borrar", new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int w) {
                    store.delete();
                    draw();
                } }).setNegativeButton("Cancelar", null).show();
    }

    private void pickPhoto() {
        try {
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), PICK_BG);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No encontré la galería", Toast.LENGTH_SHORT).show();
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        if (request != PICK_BG || result != RESULT_OK || data == null) return;
        String path = Art.importPhoto(this, data.getData(), 1600);
        if (path == null) {
            Toast.makeText(this, "No pude leer esa imagen", Toast.LENGTH_SHORT).show();
            return;
        }
        store.set("photo", path);
        set("bg", "foto");
    }
}
