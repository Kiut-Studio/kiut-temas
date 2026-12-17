package com.kiutstudio.temas;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Todo lo que se guarda: temas, tema elegido, apps del inicio y del dock. */
final class Store {
    private final SharedPreferences p;

    Store(Context c) {
        p = c.getSharedPreferences("kiut", Context.MODE_PRIVATE);
        if (!p.contains("themes")) {
            JSONObject all = new JSONObject();
            try {
                all.put("Navidad", make("nubes", 0xFFFFF4EE, 0xFFC83746, true, "dina"));
                all.put("Nubes", make("nubes", 0xFFFFEEF2, 0xFFE57C98, false, "sofi"));
            } catch (JSONException e) { throw new IllegalStateException(e); }
            p.edit().putString("themes", all.toString()).putString("current", "Navidad").apply();
        }
        presets();
        scene();
        cute();
    }

    /** Temas que vienen con la app. Se agregan una sola vez: si se borran, no vuelven. */
    private void presets() {
        if (p.getBoolean("presets2", false)) return;
        JSONObject all = themes();
        try {
            preset(all, "Frutillas", "patron", 0xFFFFE9EC, 0xFFD9486A, "sofi", "frutilla", "frutilla", 0xFF50302D, "circulo");
            preset(all, "Pastelería", "patron", 0xFFFFF4DC, 0xFFE57C98, "torta", "pancito", "", 0xFF50302D, "redondo");
            preset(all, "Dina", "color", 0xFFFFF0DA, 0xFFE89A2C, "dina_corre", "", "", 0xFF50302D, "redondo");
            preset(all, "Noche", "nubes", 0xFF23284A, 0xFF8D66C9, "dina", "", "", 0xFFFFFFFF, "redondo");
            preset(all, "Halloween", "patron", 0xFF2E1F47, 0xFFE89A2C, "dina_calabaza", "calabaza", "", 0xFFFFFFFF, "circulo");
        } catch (JSONException e) { throw new IllegalStateException(e); }
        p.edit().putString("themes", all.toString()).putBoolean("presets2", true).apply();
    }

    private void cute() {
        if (p.getBoolean("presets4", false)) return;
        JSONObject all = themes();
        try {
            styled(all, "Nubecitas", "nubecitas", "nube", 0xFFFFD9E6, 0xFFE8658B, 0xFF8A4B63, "redondo");
            styled(all, "Gatito", "gatito", "gato", 0xFFDFF3E8, 0xFFF0A050, 0xFF5B4636, "circulo");
            styled(all, "Moños", "monos", "nota", 0xFF3B2D63, 0xFFE4527A, 0xFFFFFFFF, "redondo");
        } catch (JSONException e) { throw new IllegalStateException(e); }
        p.edit().putString("themes", all.toString()).putBoolean("presets4", true).apply();
    }

    private static void styled(JSONObject all, String name, String bg, String style, int color, int frameColor,
                               int textColor, String frame) throws JSONException {
        if (all.has(name)) return;
        preset(all, name, bg, color, frameColor, "", "", "", textColor, frame);
        all.getJSONObject(name).put("style", style).put("pet", "dina_corre");
    }

    private void scene() {
        if (p.getBoolean("presets3", false)) return;
        JSONObject all = themes();
        try {
            preset(all, "Nochebuena", "nochebuena", 0xFF1E284A, 0xFFE04650, "", "", "", 0xFFFFFFFF, "redondo");
        } catch (JSONException e) { throw new IllegalStateException(e); }
        p.edit().putString("themes", all.toString()).putBoolean("presets3", true).apply();
    }

    private static void preset(JSONObject all, String name, String bg, int color, int frameColor, String mascot,
                               String pattern, String sticker, int textColor, String frame) throws JSONException {
        if (all.has(name)) return; // no pisar uno propio con el mismo nombre
        all.put(name, make(bg, color, frameColor, false, mascot).put("pattern", pattern)
                .put("sticker", sticker).put("textColor", textColor).put("frame", frame));
    }

    private static JSONObject make(String bg, int color, int frameColor, boolean xmas, String mascot) throws JSONException {
        return new JSONObject().put("bg", bg).put("color", color).put("frame", "redondo")
                .put("frameColor", frameColor).put("textColor", 0xFF50302D).put("navidad", xmas)
                .put("mascot", mascot).put("photo", "").put("icons", new JSONObject());
    }

    JSONObject themes() {
        try { return new JSONObject(p.getString("themes", "{}")); }
        catch (JSONException e) { return new JSONObject(); }
    }

    List<String> names() {
        List<String> out = new ArrayList<>();
        for (Iterator<String> i = themes().keys(); i.hasNext(); ) out.add(i.next());
        java.util.Collections.sort(out);
        return out;
    }

    String current() { return p.getString("current", "Navidad"); }

    void select(String name) { p.edit().putString("current", name).apply(); }

    JSONObject theme() {
        JSONObject t = themes().optJSONObject(current());
        return t != null ? t : new JSONObject();
    }

    void set(String key, Object value) {
        try {
            JSONObject all = themes(), t = theme();
            t.put(key, value);
            all.put(current(), t);
            p.edit().putString("themes", all.toString()).apply();
        } catch (JSONException e) { throw new IllegalStateException(e); }
    }

    void setIcon(String app, String source) {
        JSONObject icons = theme().optJSONObject("icons");
        if (icons == null) icons = new JSONObject();
        try {
            if (source == null) icons.remove(app); else icons.put(app, source);
        } catch (JSONException e) { throw new IllegalStateException(e); }
        set("icons", icons);
    }

    /** Copia el tema actual con otro nombre y lo deja elegido. */
    void duplicate(String name) {
        try {
            JSONObject all = themes();
            all.put(name, new JSONObject(theme().toString()));
            p.edit().putString("themes", all.toString()).putString("current", name).apply();
        } catch (JSONException e) { throw new IllegalStateException(e); }
    }

    /** Agrega un tema sin pisar ninguno y lo deja elegido. */
    String add(String name, JSONObject theme) {
        try {
            JSONObject all = themes();
            String free = name;
            for (int i = 2; all.has(free); i++) free = name + " " + i;
            all.put(free, theme);
            p.edit().putString("themes", all.toString()).putString("current", free).apply();
            return free;
        } catch (JSONException e) { throw new IllegalStateException(e); }
    }

    void delete() {
        JSONObject all = themes();
        if (all.length() < 2) return;
        all.remove(current());
        p.edit().putString("themes", all.toString()).putString("current", all.keys().next()).apply();
    }

    String signature() {
        java.util.TreeMap<String, Object> all = new java.util.TreeMap<String, Object>(p.getAll());
        all.remove("checked");
        return all.toString();
    }

    /** Para que el inicio se rearme cuando cambian los dibujos subidos. */
    void touch() { p.edit().putInt("rev", p.getInt("rev", 0) + 1).apply(); }

    /** true una sola vez. */
    boolean firstTime(String key) {
        if (p.getBoolean(key, false)) return false;
        p.edit().putBoolean(key, true).apply();
        return true;
    }

    /** Carpetas: en las listas del inicio y del dock figuran como "folder:id". */
    JSONObject folders() {
        try { return new JSONObject(p.getString("folders", "{}")); }
        catch (JSONException e) { return new JSONObject(); }
    }

    List<String> folderApps(String id) {
        List<String> out = new ArrayList<>();
        JSONObject f = folders().optJSONObject(id.substring(7));
        JSONArray a = f == null ? null : f.optJSONArray("apps");
        for (int i = 0; a != null && i < a.length(); i++) out.add(a.optString(i));
        return out;
    }

    String folderName(String id) {
        JSONObject f = folders().optJSONObject(id.substring(7));
        return f == null ? "" : f.optString("name");
    }

    void saveFolder(String id, String name, List<String> apps) {
        try {
            JSONObject all = folders();
            all.put(id.substring(7), new JSONObject().put("name", name).put("apps", new JSONArray(apps)));
            p.edit().putString("folders", all.toString()).apply();
        } catch (JSONException e) { throw new IllegalStateException(e); }
    }

    void removeFolder(String id) {
        JSONObject all = folders();
        all.remove(id.substring(7));
        p.edit().putString("folders", all.toString()).apply();
    }

    String text(String key, String def) { return p.getString(key, def); }
    int number(String key, int def) { return p.getInt(key, def); }
    boolean on(String key) { return p.getBoolean(key, false); }

    void put(String key, Object value) {
        SharedPreferences.Editor e = p.edit();
        if (value instanceof Boolean) e.putBoolean(key, (Boolean) value);
        else if (value instanceof Integer) e.putInt(key, (Integer) value);
        else e.putString(key, (String) value);
        e.apply();
    }

    boolean has(String key) { return p.contains(key); }

    List<String> list(String key) {
        List<String> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(p.getString(key, "[]"));
            for (int i = 0; i < a.length(); i++) out.add(a.getString(i));
        } catch (JSONException ignored) { }
        return out;
    }

    void save(String key, List<String> values) {
        p.edit().putString(key, new JSONArray(values).toString()).apply();
    }
}
