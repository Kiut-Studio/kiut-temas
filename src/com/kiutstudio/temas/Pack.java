package com.kiutstudio.temas;

import android.content.Context;
import android.net.Uri;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** Archivo .kiut: un zip con theme.json y las imágenes propias como img/0, img/1… */
final class Pack {
    private static final int LIMIT = 30 * 1024 * 1024;
    private static final String[] REFS = {"photo", "mascot", "frameImage", "sticker", "pattern", "pet", "globo1", "globo2"};

    static File export(Context c, String name, JSONObject theme) throws IOException, JSONException {
        JSONObject t = new JSONObject(theme.toString());
        Map<String, String> images = new LinkedHashMap<>(); // ruta -> entrada
        for (String key : REFS) {
            String v = t.optString(key);
            if (key.equals("photo") && !v.isEmpty()) {
                // La foto solo viaja si es el fondo que se está usando.
                t.put(key, t.optString("bg").equals("foto") ? pack(images, "", v) : "");
            } else if (v.startsWith("mio:")) t.put(key, pack(images, "mio:", v.substring(4)));
        }
        JSONObject icons = t.optJSONObject("icons");
        if (icons != null) {
            for (Iterator<String> i = icons.keys(); i.hasNext(); ) {
                String app = i.next(), v = icons.getString(app);
                if (v.startsWith("foto:")) icons.put(app, pack(images, "foto:", v.substring(5)));
                else if (v.startsWith("dibujo:mio:")) icons.put(app, pack(images, "dibujo:mio:", v.substring(11)));
            }
        }
        t.put("name", name);

        File dir = new File(c.getCacheDir(), "share");
        dir.mkdirs();
        File out = new File(dir, name.replaceAll("[^\\p{L}\\p{N} _-]", "").trim() + ".kiut");
        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(out))) {
            zip.putNextEntry(new ZipEntry("theme.json"));
            zip.write(t.toString().getBytes("UTF-8"));
            for (Map.Entry<String, String> e : images.entrySet()) {
                File f = new File(e.getKey());
                if (!f.isFile()) continue;
                zip.putNextEntry(new ZipEntry(e.getValue()));
                try (InputStream in = new FileInputStream(f)) { copy(in, zip, LIMIT); }
            }
        }
        return out;
    }

    /** Cambia una ruta del teléfono por una marca portable: prefijo + "@img/n". */
    private static String pack(Map<String, String> images, String prefix, String path) {
        String entry = images.get(path);
        if (entry == null) {
            entry = "img/" + images.size();
            images.put(path, entry);
        }
        return prefix + "@" + entry;
    }

    /** Agrega el tema del archivo y devuelve su nombre. Falla si no es un tema válido. */
    static String load(Context c, Uri uri, Store store) throws IOException, JSONException {
        String json = null;
        Map<String, byte[]> images = new HashMap<>();
        int left = LIMIT;
        try (InputStream in = c.getContentResolver().openInputStream(uri);
             ZipInputStream zip = new ZipInputStream(in)) {
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) {
                boolean theme = e.getName().equals("theme.json");
                // Los nombres del zip nunca se usan como rutas.
                if (!theme && !e.getName().matches("img/\\d{1,3}")) continue;
                ByteArrayOutputStream data = new ByteArrayOutputStream();
                left -= copy(zip, data, left);
                if (theme) json = data.toString("UTF-8");
                else images.put(e.getName(), data.toByteArray());
            }
        }
        if (json == null) throw new IOException("sin theme.json");
        JSONObject t = new JSONObject(json);
        Map<String, String> saved = new HashMap<>();
        for (String key : REFS) {
            if (!t.has(key)) continue;
            String v = t.getString(key);
            boolean drawing = !key.equals("photo");
            // Se descarta cualquier ruta ajena: solo valen dibujos incluidos y marcas "@img/n".
            if (v.startsWith("mio:@")) t.put(key, "mio:" + write(c, v.substring(5), images, saved, true));
            else if (!drawing && v.startsWith("@")) t.put(key, write(c, v.substring(1), images, saved, false));
            else if (!drawing || !v.matches("[a-z_]*")) t.put(key, "");
        }
        JSONObject icons = t.optJSONObject("icons"), clean = new JSONObject();
        if (icons != null) {
            for (Iterator<String> i = icons.keys(); i.hasNext(); ) {
                String app = i.next(), v = icons.getString(app);
                if (v.startsWith("foto:@")) clean.put(app, "foto:" + write(c, v.substring(6), images, saved, false));
                else if (v.startsWith("dibujo:mio:@"))
                    clean.put(app, "dibujo:mio:" + write(c, v.substring(12), images, saved, true));
                else if (v.matches("dibujo:[a-z_]+")) clean.put(app, v);
            }
        }
        t.put("icons", clean);
        String wanted = t.optString("name").trim();
        t.remove("name");
        return store.add(wanted.isEmpty() ? "Tema recibido" : wanted, t);
    }

    private static String write(Context c, String entry, Map<String, byte[]> images, Map<String, String> saved,
                                boolean drawing) throws IOException {
        String key = entry + drawing, path = saved.get(key);
        if (path != null) return path;
        byte[] data = images.get(entry);
        if (data == null) return "";
        File dir = drawing ? new File(c.getFilesDir(), "dibujos") : c.getFilesDir();
        dir.mkdirs();
        File f = new File(dir, System.currentTimeMillis() + "_" + saved.size() + ".png");
        try (OutputStream out = new FileOutputStream(f)) { out.write(data); }
        saved.put(key, f.getPath());
        return f.getPath();
    }

    private static int copy(InputStream in, OutputStream out, int limit) throws IOException {
        byte[] buf = new byte[65536];
        int total = 0;
        for (int n; (n = in.read(buf)) > 0; ) {
            total += n;
            if (total > limit) throw new IOException("demasiado grande");
            out.write(buf, 0, n);
        }
        return total;
    }
}
