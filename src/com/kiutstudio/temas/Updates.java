package com.kiutstudio.temas;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Mira en la página de Kiut Studio si hay una versión nueva y ofrece bajarla. */
final class Updates {
    static final String BASE = "https://kiut-studio.github.io/kiut-temas/";

    /** asked: lo pidió la persona, así que se avisa también cuando no hay nada. */
    static void check(final Activity a, final Store store, final boolean asked) {
        long now = System.currentTimeMillis();
        String last = store.text("checked", "0");
        if (!asked && now - Long.parseLong(last) < 6 * 3600 * 1000L) return;
        new Thread(new Runnable() {
            public void run() {
                try {
                    HttpURLConnection h = (HttpURLConnection) new URL(BASE + "version.json?t=" + System.currentTimeMillis()).openConnection();
                    h.setConnectTimeout(8000);
                    h.setReadTimeout(8000);
                    final JSONObject v;
                    try (InputStream in = h.getInputStream()) {
                        ByteArrayOutputStream out = new ByteArrayOutputStream();
                        byte[] buf = new byte[4096];
                        for (int n; (n = in.read(buf)) > 0 && out.size() < 200000; ) out.write(buf, 0, n);
                        v = new JSONObject(out.toString("UTF-8"));
                    }
                    final int mine = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionCode;
                    store.put("checked", String.valueOf(System.currentTimeMillis()));
                    a.runOnUiThread(new Runnable() {
                        public void run() { offer(a, v, mine, asked); }
                    });
                } catch (Exception e) { // sin internet o página caída: no molestar
                    if (asked) a.runOnUiThread(new Runnable() {
                        public void run() { toast(a, "No pude revisar. ¿Hay internet?"); }
                    });
                }
            }
        }).start();
    }

    private static void offer(final Activity a, JSONObject v, int mine, boolean asked) {
        final String apk = v.optString("apk");
        if (a.isFinishing() || v.optInt("versionCode") <= mine || !apk.matches("kiut-temas-[0-9.]+\\.apk")) {
            if (asked) toast(a, "Ya tenés la última versión");
            return;
        }
        String what = "";
        JSONArray news = v.optJSONArray("novedades");
        if (news != null && news.length() > 0) what = news.optJSONObject(0).optString("titulo");
        Ui.menu(a, "Versión " + v.optString("version") + (what.isEmpty() ? "" : ": " + what),
                new String[]{"⬇  Descargar actualización", "Después"}, new Runnable[]{
                        new Runnable() {
                            public void run() {
                                try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(BASE + apk))); }
                                catch (ActivityNotFoundException e) { toast(a, "No encontré un navegador"); }
                            }
                        },
                        new Runnable() { public void run() { } }});
    }

    private static void toast(Activity a, String s) { Toast.makeText(a, s, Toast.LENGTH_LONG).show(); }
}
