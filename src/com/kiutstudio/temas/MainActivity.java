package com.kiutstudio.temas;

import android.app.Activity;
import android.app.ActivityOptions;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONObject;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pantalla de inicio: reloj, páginas de apps, dock y cajón. */
public class MainActivity extends Activity implements Swipe.Listener {
    private static final int PICK_ICON = 1, COLUMNS = 4, DOCK = 4;

    private Store store;
    private JSONObject theme;
    private final Map<String, ResolveInfo> apps = new LinkedHashMap<>();
    private final Map<String, Bitmap> icons = new HashMap<>();
    private Wallpaper wallpaper;
    private LinearLayout grid, dock, drawer;
    private TextView dots;
    private Drawer adapter;
    private EditText search;
    private int page, pages = 1;
    private String picking, shown;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        if (state != null) picking = state.getString("picking");
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("picking", picking);
    }

    @Override protected void onResume() {
        super.onResume();
        loadApps();
        firstRun();
        if (!signature().equals(shown)) build();
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        page = 0;
        closeDrawer(false);
        if (grid != null) fillGrid();
    }

    @Override public void onBackPressed() { closeDrawer(true); }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void loadApps() {
        final PackageManager pm = getPackageManager();
        List<ResolveInfo> found = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        final Collator order = Collator.getInstance();
        Collections.sort(found, new java.util.Comparator<ResolveInfo>() { public int compare(ResolveInfo a, ResolveInfo b) { return order.compare(label(a), label(b)); } });
        apps.clear();
        for (ResolveInfo r : found) {
            if (r.activityInfo.packageName.equals(getPackageName())) continue;
            apps.put(new ComponentName(r.activityInfo.packageName, r.activityInfo.name).flattenToString(), r);
        }
    }

    private String label(ResolveInfo r) { return r.loadLabel(getPackageManager()).toString(); }

    /** La primera vez: teléfono, mensajes, navegador y cámara al dock; el resto al inicio. */
    private void firstRun() {
        if (store.has("home")) return;
        Intent[] basics = {
                new Intent(Intent.ACTION_DIAL),
                new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
                new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
                new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)};
        List<String> bottom = new ArrayList<>(), home = new ArrayList<>();
        for (Intent i : basics) {
            ResolveInfo r = getPackageManager().resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY);
            if (r == null) continue;
            for (String key : apps.keySet())
                if (key.startsWith(r.activityInfo.packageName + "/") && !bottom.contains(key)) {
                    bottom.add(key);
                    break;
                }
        }
        for (String key : apps.keySet()) if (!bottom.contains(key)) home.add(key);
        store.save("dock", bottom);
        store.save("home", home);
    }

    private String signature() { return store.signature() + apps.keySet(); }

    private void build() {
        shown = signature();
        theme = store.theme();
        icons.clear();
        int text = theme.optInt("textColor", 0xFF50302D), base = theme.optInt("color", 0xFFFFF4EE);
        getWindow().setStatusBarColor(base);
        getWindow().setNavigationBarColor(base);
        getWindow().setBackgroundDrawable(new ColorDrawable(base));
        boolean light = Art.light(base);
        getWindow().getDecorView().setSystemUiVisibility(light ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | 0x10 : 0);

        FrameLayout root = new FrameLayout(this);
        wallpaper = new Wallpaper(this);
        wallpaper.apply(theme);
        root.addView(wallpaper);

        Swipe home = new Swipe(this, this);
        home.setOrientation(LinearLayout.VERTICAL);
        home.addView(clock("H:mm", "h:mm", 64, text), new LinearLayout.LayoutParams(-1, -2));
        home.addView(clock("EEEE d 'de' MMMM", "EEEE d 'de' MMMM", 16, text));
        ((LinearLayout.LayoutParams) home.getChildAt(0).getLayoutParams()).topMargin = dp(36);
        grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, 0, 1);
        gp.topMargin = dp(16);
        home.addView(grid, gp);
        dots = new TextView(this);
        dots.setGravity(Gravity.CENTER);
        dots.setTextColor(text);
        dots.setTextSize(16);
        dots.setPadding(0, dp(6), 0, dp(6));
        dots.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { up(); } });
        home.addView(dots, new LinearLayout.LayoutParams(-1, -2));
        dock = new LinearLayout(this);
        dock.setPadding(0, 0, 0, dp(10));
        home.addView(dock, new LinearLayout.LayoutParams(-1, -2));
        root.addView(home);

        root.addView(buildDrawer(text, base));
        setContentView(root);

        for (String key : store.list("dock")) if (apps.containsKey(key)) dock.addView(cell(key, false, true), weight());
        grid.addOnLayoutChangeListener(new View.OnLayoutChangeListener() { public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
            if (b - t != ob - ot) v.post(new Runnable() { public void run() { fillGrid(); } });
        } });
    }

    private TextClock clock(String h24, String h12, int size, int color) {
        TextClock c = new TextClock(this);
        c.setFormat24Hour(h24);
        c.setFormat12Hour(h12);
        c.setTextSize(size);
        c.setTextColor(color);
        c.setGravity(Gravity.CENTER);
        c.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        return c;
    }

    private LinearLayout.LayoutParams weight() { return new LinearLayout.LayoutParams(0, -2, 1); }

    private List<String> installed(String list) {
        List<String> out = store.list(list);
        out.retainAll(apps.keySet());
        return out;
    }

    private void fillGrid() {
        if (grid == null || grid.getHeight() == 0) return;
        List<String> keys = installed("home");
        int rows = Math.max(1, grid.getHeight() / dp(96)), size = rows * COLUMNS;
        pages = Math.max(1, (keys.size() + size - 1) / size);
        page = Math.max(0, Math.min(page, pages - 1));
        grid.removeAllViews();
        LinearLayout row = null;
        for (int i = 0; i < rows * COLUMNS; i++) {
            if (i % COLUMNS == 0) {
                row = new LinearLayout(this);
                grid.addView(row, new LinearLayout.LayoutParams(-1, 0, 1));
            }
            int n = page * size + i;
            row.addView(n < keys.size() ? cell(keys.get(n), true, false) : new View(this), weight());
        }
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < pages && pages > 1; i++) s.append(i == page ? "● " : "○ ");
        dots.setText(s.toString() + " ︿");
    }

    private Bitmap icon(String key) {
        Bitmap b = icons.get(key);
        if (b == null) {
            JSONObject custom = theme.optJSONObject("icons");
            String source = custom == null ? null : custom.optString(key, null);
            b = Art.icon(this, theme, apps.get(key).loadIcon(getPackageManager()), source, dp(60));
            icons.put(key, b);
        }
        return b;
    }

    private View cell(String key, boolean named, boolean inDock) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView image = new ImageView(this);
        image.setImageBitmap(icon(key));
        box.addView(image, dp(60), dp(60));
        if (named) {
            TextView t = new TextView(this);
            t.setText(label(apps.get(key)));
            t.setTextColor(theme.optInt("textColor", 0xFF50302D));
            t.setTextSize(12);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER);
            box.addView(t, new LinearLayout.LayoutParams(-1, -2));
        }
        box.setContentDescription(label(apps.get(key)));
        box.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { launch(key, v); } });
        box.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) {
            appMenu(key, inDock);
            return true;
        } });
        box.setOnTouchListener(PRESS);
        return box;
    }

    /** El ícono se achica un poquito al tocarlo y vuelve. */
    private static final View.OnTouchListener PRESS = new View.OnTouchListener() {
        public boolean onTouch(View v, MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                float k = a == MotionEvent.ACTION_DOWN ? .88f : 1f;
                v.animate().scaleX(k).scaleY(k).setDuration(110).start();
            }
            return false;
        }
    };

    private void launch(String key, View from) {
        try {
            startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    .setComponent(ComponentName.unflattenFromString(key))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
                    ActivityOptions.makeScaleUpAnimation(from, 0, 0, from.getWidth(), from.getHeight()).toBundle());
        } catch (ActivityNotFoundException | SecurityException e) {
            toast("No se pudo abrir");
        }
    }

    private void appMenu(String key, boolean inDock) {
        List<String> home = installed("home"), bottom = installed("dock");
        List<String> names = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        names.add("Elegir un dibujo");
        actions.add(new Runnable() { public void run() { pickDrawing(key); } });
        names.add("Usar una foto");
        actions.add(new Runnable() { public void run() { pickPhoto(key); } });
        names.add("Ícono original");
        actions.add(new Runnable() { public void run() { setIcon(key, null); } });
        String list = inDock ? "dock" : "home";
        List<String> mine = inDock ? bottom : home;
        int at = mine.indexOf(key);
        if (at > 0) {
            names.add("Mover antes");
            actions.add(new Runnable() { public void run() { move(list, mine, at, at - 1); } });
        }
        if (at >= 0 && at < mine.size() - 1) {
            names.add("Mover después");
            actions.add(new Runnable() { public void run() { move(list, mine, at, at + 1); } });
        }
        if (!home.contains(key)) {
            names.add("Poner en el inicio");
            actions.add(new Runnable() { public void run() { place(key, home, bottom, "home"); } });
        }
        if (!bottom.contains(key) && bottom.size() < DOCK) {
            names.add("Poner en el dock");
            actions.add(new Runnable() { public void run() { place(key, home, bottom, "dock"); } });
        }
        if (at >= 0) {
            names.add("Quitar de acá");
            actions.add(new Runnable() { public void run() {
                mine.remove(key);
                store.save(list, mine);
                build();
            } });
        }
        String pkg = ComponentName.unflattenFromString(key).getPackageName();
        names.add("Información de la app");
        actions.add(new Runnable() { public void run() { open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg))); } });
        names.add("Desinstalar");
        actions.add(new Runnable() { public void run() { open(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + pkg))); } });
        new AlertDialog.Builder(this).setTitle(label(apps.get(key)))
                .setItems(names.toArray(new String[0]), new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int i) { actions.get(i).run(); } }).show();
    }

    private void move(String list, List<String> keys, int from, int to) {
        Collections.swap(keys, from, to);
        store.save(list, keys);
        build();
    }

    private void place(String key, List<String> home, List<String> bottom, String target) {
        home.remove(key);
        bottom.remove(key);
        (target.equals("home") ? home : bottom).add(key);
        store.save("home", home);
        store.save("dock", bottom);
        build();
    }

    private void setIcon(String key, String source) {
        store.setIcon(key, source);
        build();
    }

    private void pickDrawing(String key) {
        GridView g = new GridView(this);
        g.setNumColumns(4);
        g.setPadding(dp(12), dp(12), dp(12), dp(12));
        g.setVerticalSpacing(dp(8));
        g.setAdapter(new BaseAdapter() {
            public int getCount() { return Art.DRAWINGS.length; }
            public Object getItem(int i) { return Art.DRAWINGS[i]; }
            public long getItemId(int i) { return i; }
            public View getView(int i, View old, ViewGroup parent) {
                ImageView v = new ImageView(MainActivity.this);
                v.setImageBitmap(Art.icon(MainActivity.this, theme, null, "dibujo:" + Art.DRAWINGS[i], dp(60)));
                v.setLayoutParams(new GridView.LayoutParams(-1, dp(64)));
                return v;
            }
        });
        AlertDialog d = new AlertDialog.Builder(this).setTitle("Dibujos de Sofi").setView(g).show();
        g.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() { public void onItemClick(android.widget.AdapterView<?> a, View v, int i, long id) {
            d.dismiss();
            setIcon(key, "dibujo:" + Art.DRAWINGS[i]);
        } });
    }

    private void pickPhoto(String key) {
        picking = key;
        try {
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), PICK_ICON);
        } catch (ActivityNotFoundException e) { toast("No encontré la galería"); }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        if (request != PICK_ICON || result != RESULT_OK || data == null || picking == null) return;
        String path = Art.importPhoto(this, data.getData(), 512);
        if (path == null) toast("No pude leer esa imagen");
        else store.setIcon(picking, "foto:" + path);
    }

    private View buildDrawer(int text, int base) {
        drawer = new LinearLayout(this);
        drawer.setOrientation(LinearLayout.VERTICAL);
        drawer.setBackgroundColor(base);
        drawer.setClickable(true);
        drawer.setVisibility(View.GONE);
        search = new EditText(this);
        search.setHint("Buscar app…");
        search.setSingleLine(true);
        search.setTextColor(text);
        search.setHintTextColor(text & 0x88FFFFFF);
        drawer.addView(search, new LinearLayout.LayoutParams(-1, -2));
        GridView g = new GridView(this);
        g.setNumColumns(COLUMNS);
        g.setVerticalSpacing(dp(14));
        g.setPadding(0, dp(8), 0, dp(8));
        adapter = new Drawer();
        g.setAdapter(adapter);
        drawer.addView(g, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView close = new TextView(this);
        close.setText("﹀  Cerrar");
        close.setGravity(Gravity.CENTER);
        close.setTextColor(text);
        close.setPadding(0, dp(12), 0, dp(12));
        close.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { closeDrawer(true); } });
        drawer.addView(close, new LinearLayout.LayoutParams(-1, -2));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { adapter.filter(s.toString()); }
            public void afterTextChanged(Editable e) { }
        });
        return drawer;
    }

    private final class Drawer extends BaseAdapter {
        private List<String> keys = new ArrayList<>(apps.keySet());

        void filter(String q) {
            keys = new ArrayList<>();
            for (Map.Entry<String, ResolveInfo> e : apps.entrySet())
                if (label(e.getValue()).toLowerCase().contains(q.toLowerCase())) keys.add(e.getKey());
            notifyDataSetChanged();
        }

        public int getCount() { return keys.size() + 1; }
        public Object getItem(int i) { return i; }
        public long getItemId(int i) { return i; }

        public View getView(int i, View old, ViewGroup parent) {
            if (i < keys.size()) return cell(keys.get(i), true, false);
            // Último casillero: el editor de temas.
            TextView t = new TextView(MainActivity.this);
            t.setText("🎨\nMis temas");
            t.setTextSize(16);
            t.setGravity(Gravity.CENTER);
            t.setTextColor(theme.optInt("textColor", 0xFF50302D));
            t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openThemes(); } });
            return t;
        }
    }

    private void closeDrawer(boolean smooth) {
        if (drawer == null || drawer.getVisibility() != View.VISIBLE) return;
        search.setText("");
        drawer.animate().cancel();
        if (!smooth) {
            drawer.setVisibility(View.GONE);
            return;
        }
        drawer.animate().translationY(drawer.getHeight() / 4f).alpha(0).setDuration(180)
                .withEndAction(new Runnable() { public void run() { drawer.setVisibility(View.GONE); } }).start();
    }

    @Override public void drag(float dx) {
        boolean edge = (dx > 0 && page == 0) || (dx < 0 && page == pages - 1);
        grid.animate().cancel();
        grid.setTranslationX(edge ? dx * .25f : dx);
    }

    @Override public void release(final int step) {
        grid.animate().cancel();
        if (step == 0 || page + step < 0 || page + step >= pages) {
            grid.animate().translationX(0).setDuration(200).setInterpolator(new DecelerateInterpolator()).start();
            return;
        }
        grid.animate().translationX(-step * grid.getWidth()).setDuration(110).setInterpolator(new LinearInterpolator())
                .withEndAction(new Runnable() {
                    public void run() {
                        page += step;
                        fillGrid();
                        grid.setTranslationX(step * grid.getWidth());
                        grid.animate().translationX(0).setDuration(220)
                                .setInterpolator(new DecelerateInterpolator(1.6f)).start();
                    }
                }).start();
    }

    @Override public void up() {
        drawer.animate().cancel();
        drawer.setVisibility(View.VISIBLE);
        drawer.setTranslationY(getResources().getDisplayMetrics().heightPixels / 4f);
        drawer.setAlpha(0);
        drawer.animate().translationY(0).alpha(1).setDuration(240)
                .setInterpolator(new DecelerateInterpolator(1.6f)).withEndAction(null).start();
    }

    @Override public void hold() {
        String[] items = {"🎨 Mis temas", "🏠 Elegir app de inicio", "📱 Todas las apps"};
        new AlertDialog.Builder(this).setTitle("Kiut Temas").setItems(items, new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int i) {
            if (i == 0) openThemes();
            else if (i == 1) open(new Intent(Settings.ACTION_HOME_SETTINGS));
            else up();
        } }).show();
    }

    private void openThemes() {
        closeDrawer(false);
        startActivity(new Intent(this, ThemeActivity.class));
    }

    private void open(Intent i) {
        try { startActivity(i); }
        catch (ActivityNotFoundException | SecurityException e) { toast("Este teléfono no lo permite desde acá"); }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
