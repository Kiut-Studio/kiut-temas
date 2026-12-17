package com.kiutstudio.temas;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.ActivityOptions;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.animation.PathInterpolator;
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
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Pantalla de inicio: reloj, páginas de apps, dock y cajón. */
public class MainActivity extends Activity implements Swipe.Listener {
    private static final int PICK_ICON = 1, COLUMNS = 4, DOCK = 4;

    private Store store;
    private JSONObject theme;
    private final Map<String, ResolveInfo> apps = new LinkedHashMap<>();
    private Map<String, Bitmap> icons = new ConcurrentHashMap<>();
    private final Map<String, String> labels = new HashMap<>();
    private final ExecutorService painter = Executors.newSingleThreadExecutor();
    private String iconStyle = "";
    private int gridHeight;
    private Wallpaper wallpaper;
    private LinearLayout dock;
    private Swipe home, drawer;
    private FrameLayout grid;
    private GridView all;
    private ValueAnimator sliding, opening;
    private float position, open;
    private TextView dots;
    private Drawer adapter;
    private EditText search;
    private int page, pages = 1;
    private String picking, shown;
    private int rows = 1;
    private Drag held;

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
        sortGames();
        if (!signature().equals(shown)) build();
        if (store.firstTime("tutorial")) Tutorial.show(this);
        else Updates.check(this, store, false);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        page = 0;
        closeDrawer(false);
        if (grid != null) show(0);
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
        labels.clear();
        for (ResolveInfo r : found) {
            if (r.activityInfo.packageName.equals(getPackageName())) continue;
            apps.put(new ComponentName(r.activityInfo.packageName, r.activityInfo.name).flattenToString(), r);
        }
    }

    private String label(ResolveInfo r) {
        String id = r.activityInfo.packageName + "/" + r.activityInfo.name;
        String name = labels.get(id);
        if (name == null) labels.put(id, name = r.loadLabel(getPackageManager()).toString());
        return name;
    }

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

    private String signature() { return store.signature() + apps.keySet()
            + java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR); }

    private void build() {
        shown = signature();
        theme = store.theme();
        String style0 = theme.toString() + store.number("rev", 0);
        if (!style0.equals(iconStyle)) {
            iconStyle = style0;
            icons = new ConcurrentHashMap<>();
        }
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

        home = new Swipe(this, this);
        home.setOrientation(LinearLayout.VERTICAL);
        int style = store.number("clockStyle", 0);
        if (style == 0 && !Cute.style(theme).isEmpty()) style = 2; // los estilos traen su reloj en forma
        if (style == 0) {
            home.addView(clock("H:mm", "h:mm", 64, text), new LinearLayout.LayoutParams(-1, -2));
            home.addView(clock("EEEE d 'de' MMMM", "EEEE d 'de' MMMM", 16, text));
        } else {
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
            cp.gravity = Gravity.CENTER_HORIZONTAL;
            home.addView(Extra.clock(this, theme, style == 1), cp);
        }
        ((LinearLayout.LayoutParams) home.getChildAt(0).getLayoutParams()).topMargin = dp(style == 0 ? 36 : 22);
        addWidgets();
        grid = new FrameLayout(this);
        open = 0;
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
        root.setOnDragListener(dragging);
        setContentView(root);

        for (String key : installed("dock")) dock.addView(cell(key, false, true), weight());
        fillGrid(); // si ya se conoce el alto, no queda ni un cuadro vacío
        for (String key : apps.keySet()) paint(key, null); // deja listo el cajón
        grid.addOnLayoutChangeListener(new View.OnLayoutChangeListener() { public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
            if (b - t != ob - ot) v.post(new Runnable() { public void run() { fillGrid(); } });
        } });
    }

    private void addWidgets() {
        LinearLayout row = new LinearLayout(this);
        row.setPadding(dp(14), dp(14), dp(14), 0);
        if (store.on("countOn")) widget(row, Widgets.countdown(this, store), "countOn", "Cuenta regresiva");
        if (store.on("frameOn")) widget(row, Widgets.frame(this, store, theme), "frameOn", "Marco de fotos");
        if (store.on("calOn")) widget(row, Extra.calendar(this, theme), "calOn", "Calendario");
        if (store.on("petOn")) widget(row, Extra.pet(this, theme), "petOn", "Mascota");
        if (row.getChildCount() > 0) home.addView(row, new LinearLayout.LayoutParams(-1, dp(132)));
    }

    private void widget(LinearLayout row, View v, final String key, final String title) {
        v.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View x) {
                Ui.menu(MainActivity.this, title, new String[]{"Configurar", "Quitar"}, new Runnable[]{
                        new Runnable() { public void run() { openThemes(); } },
                        new Runnable() { public void run() { store.put(key, false); build(); } }});
                return true;
            }
        });
        if (key.equals("petOn")) v.setClickable(true);
        else v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { openThemes(); } });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
        p.setMargins(dp(5), 0, dp(5), 0);
        row.addView(v, p);
    }

    private TextClock clock(String h24, String h12, int size, int color) {
        TextClock c = new TextClock(this);
        c.setFormat24Hour(h24);
        c.setFormat12Hour(h12);
        c.setTextSize(size);
        c.setTypeface(Ui.font(this, size > 30));
        c.setTextColor(color);
        c.setGravity(Gravity.CENTER);
        c.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        return c;
    }

    private LinearLayout.LayoutParams weight() { return new LinearLayout.LayoutParams(0, -2, 1); }

    private List<String> installed(String list) {
        List<String> out = store.list(list);
        for (java.util.Iterator<String> i = out.iterator(); i.hasNext(); ) {
            String key = i.next();
            if (key.startsWith("folder:") ? store.folderName(key).isEmpty() : !apps.containsKey(key)) i.remove();
        }
        return out;
    }

    private void fillGrid() {
        if (grid == null) return;
        if (grid.getHeight() > 0) gridHeight = grid.getHeight();
        if (gridHeight == 0) return;
        List<String> keys = installed("home");
        rows = Math.max(1, gridHeight / dp(96));
        int size = rows * COLUMNS;
        pages = Math.max(1, (keys.size() + size - 1) / size);
        page = Math.max(0, Math.min(page, pages - 1));
        grid.removeAllViews();
        // Todas las páginas quedan una al lado de la otra, así la siguiente se ve venir.
        for (int p = 0; p < pages; p++) {
            LinearLayout sheet = new LinearLayout(this);
            sheet.setOrientation(LinearLayout.VERTICAL);
            LinearLayout row = null;
            for (int i = 0; i < size; i++) {
                if (i % COLUMNS == 0) {
                    row = new LinearLayout(this);
                    sheet.addView(row, new LinearLayout.LayoutParams(-1, 0, 1));
                }
                int n = p * size + i;
                row.addView(n < keys.size() ? cell(keys.get(n), true, false) : new View(this), weight());
            }
            grid.addView(sheet, new FrameLayout.LayoutParams(-1, -1));
        }
        show(page);
    }

    /** Mueve las páginas; at puede quedar entre dos mientras se arrastra. */
    private void show(float at) {
        position = at;
        int width = grid.getWidth();
        for (int i = 0; i < grid.getChildCount(); i++) {
            View sheet = grid.getChildAt(i);
            sheet.setTranslationX((i - at) * width);
            sheet.setVisibility(Math.abs(i - at) < 1 ? View.VISIBLE : View.INVISIBLE);
        }
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < pages && pages > 1; i++) b.append(i == Math.round(at) ? "● " : "○ ");
        dots.setText(b + " ︿");
    }

    private Bitmap icon(String key) {
        Bitmap b = icons.get(key);
        if (b == null) icons.put(key, b = render(theme, apps.get(key), key));
        return b;
    }

    private Bitmap render(JSONObject look, ResolveInfo app, String key) {
        JSONObject custom = look.optJSONObject("icons");
        String source = custom == null ? null : custom.optString(key, null);
        return Art.icon(this, look, app.loadIcon(getPackageManager()), source, dp(60));
    }

    /** Dibuja el ícono aparte y lo pone cuando está listo, sin trabar la pantalla. */
    private void paint(final String key, final ImageView into) {
        final Map<String, Bitmap> store0 = icons;
        final JSONObject look = theme;
        final ResolveInfo app = apps.get(key);
        Bitmap ready = store0.get(key);
        if (ready != null) {
            if (into != null) into.setImageBitmap(ready);
            return;
        }
        painter.execute(new Runnable() {
            public void run() {
                Bitmap b = store0.get(key);
                if (b == null) store0.put(key, b = render(look, app, key));
                final Bitmap done = b;
                if (into != null) into.post(new Runnable() { public void run() { into.setImageBitmap(done); } });
            }
        });
    }

    private View cell(String key, boolean named, boolean inDock) {
        if (key.startsWith("folder:")) return folderCell(key, named, inDock);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView image = new ImageView(this);
        paint(key, image);
        box.addView(image, dp(60), dp(60));
        if (named) {
            TextView t = new TextView(this);
            t.setText(label(apps.get(key)));
            t.setTextColor(theme.optInt("textColor", 0xFF50302D));
            t.setTextSize(12);
            t.setTypeface(Ui.font(this, false));
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER);
            box.addView(t, new LinearLayout.LayoutParams(-1, -2));
        }
        box.setContentDescription(label(apps.get(key)));
        box.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { launch(key, v); } });
        box.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) {
            if (grab(v, key, inDock)) return true;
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
        names.add("Mover a una carpeta");
        actions.add(new Runnable() { public void run() { toFolder(key); } });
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
        Ui.menu(this, label(apps.get(key)), names.toArray(new String[0]), actions.toArray(new Runnable[0]));
    }

    private View folderCell(final String id, boolean named, final boolean inDock) {
        int size = dp(60), mini = dp(21);
        Bitmap tile = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(tile);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        p.setColor(0xE6FFFFFF);
        c.drawRoundRect(new RectF(0, 0, size, size), size * .28f, size * .28f, p);
        int n = 0;
        for (String app : store.folderApps(id)) {
            if (!apps.containsKey(app)) continue;
            float x = dp(7) + (n % 2) * (mini + dp(4)), y = dp(7) + (n / 2) * (mini + dp(4));
            c.drawBitmap(icon(app), null, new RectF(x, y, x + mini, y + mini), p);
            if (++n == 4) break;
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView image = new ImageView(this);
        image.setImageBitmap(tile);
        box.addView(image, size, size);
        if (named) {
            TextView t = new TextView(this);
            t.setText(store.folderName(id));
            t.setTextColor(theme.optInt("textColor", 0xFF50302D));
            t.setTextSize(12);
            t.setTypeface(Ui.font(this, false));
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER);
            box.addView(t, new LinearLayout.LayoutParams(-1, -2));
        }
        box.setContentDescription(store.folderName(id));
        box.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openFolder(id); } });
        box.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                if (grab(v, id, inDock)) return true;
                folderMenu(id, inDock);
                return true;
            }
        });
        box.setOnTouchListener(PRESS);
        return box;
    }

    private void openFolder(final String id) {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final android.app.Dialog[] d = new android.app.Dialog[1];
        LinearLayout row = null;
        int n = 0;
        for (final String app : store.folderApps(id)) {
            if (!apps.containsKey(app)) continue;
            if (n % COLUMNS == 0) {
                row = new LinearLayout(this);
                row.setPadding(0, 0, 0, dp(14));
                body.addView(row);
            }
            LinearLayout v = (LinearLayout) cell(app, true, false);
            ((TextView) v.getChildAt(1)).setTextColor(Ui.INK);
            v.setOnClickListener(new View.OnClickListener() {
                public void onClick(View x) {
                    launch(app, x);
                    d[0].dismiss();
                }
            });
            v.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View x) {
                    d[0].dismiss();
                    Ui.menu(MainActivity.this, label(apps.get(app)), new String[]{"Sacar de la carpeta"},
                            new Runnable[]{new Runnable() { public void run() { takeOut(id, app); } }});
                    return true;
                }
            });
            row.addView(v, weight());
            n++;
        }
        while (row != null && n++ % COLUMNS != 0) row.addView(new View(this), weight());
        body.addView(Ui.pill(this, "＋  Elegir apps", Ui.GRAY, Ui.INK, new Runnable() {
            public void run() {
                d[0].dismiss();
                chooseApps(id);
            }
        }));
        d[0] = Ui.sheet(this, store.folderName(id), body);
    }

    private void folderMenu(final String id, final boolean inDock) {
        final String list = inDock ? "dock" : "home";
        final List<String> mine = installed(list);
        final int at = mine.indexOf(id);
        List<String> names = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        names.add("Elegir apps");
        actions.add(new Runnable() { public void run() { chooseApps(id); } });
        names.add("Cambiar nombre");
        actions.add(new Runnable() { public void run() {
            askName(store.folderName(id), new Named() { public void done(String name) {
                store.saveFolder(id, name, store.folderApps(id));
                build();
            } });
        } });
        if (at > 0) {
            names.add("Mover antes");
            actions.add(new Runnable() { public void run() { move(list, mine, at, at - 1); } });
        }
        if (at >= 0 && at < mine.size() - 1) {
            names.add("Mover después");
            actions.add(new Runnable() { public void run() { move(list, mine, at, at + 1); } });
        }
        names.add("Deshacer carpeta");
        actions.add(new Runnable() { public void run() {
            List<String> home = installed("home"), bottom = installed("dock");
            for (String app : store.folderApps(id))
                if (apps.containsKey(app) && !home.contains(app) && !bottom.contains(app)) home.add(app);
            home.remove(id);
            bottom.remove(id);
            store.removeFolder(id);
            store.save("home", home);
            store.save("dock", bottom);
            build();
        } });
        Ui.menu(this, store.folderName(id), names.toArray(new String[0]), actions.toArray(new Runnable[0]));
    }

    private interface Named { void done(String name); }

    private void askName(String current, final Named then) {
        final EditText input = new EditText(this);
        input.setText(current);
        input.setHint("Nombre de la carpeta");
        input.setSingleLine(true);
        input.setBackground(Ui.box(this, Ui.GRAY, 20));
        input.setPadding(dp(18), dp(14), dp(18), dp(14));
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.addView(input, new LinearLayout.LayoutParams(-1, -2));
        final android.app.Dialog[] d = new android.app.Dialog[1];
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(12);
        body.addView(Ui.pill(this, "Guardar", Ui.BLUE, 0xFFFFFFFF, new Runnable() {
            public void run() {
                String name = input.getText().toString().trim();
                if (name.isEmpty()) return;
                d[0].dismiss();
                then.done(name);
            }
        }), p);
        d[0] = Ui.sheet(this, "Carpeta", body);
    }

    /** Mete la app en una carpeta existente o en una nueva. */
    private void toFolder(final String app) {
        List<String> names = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        names.add("＋  Carpeta nueva");
        actions.add(new Runnable() { public void run() {
            askName("", new Named() { public void done(String name) {
                String id = "folder:" + System.currentTimeMillis();
                store.saveFolder(id, name, new ArrayList<String>());
                List<String> home = installed("home");
                int at = home.indexOf(app);
                List<String> raw = store.list("home");
                raw.add(at < 0 ? 0 : at, id);
                store.save("home", raw);
                List<String> one = new ArrayList<>();
                one.add(app);
                fill(id, one);
                chooseApps(id);
            } });
        } });
        java.util.Iterator<String> ids = store.folders().keys();
        while (ids.hasNext()) {
            final String id = "folder:" + ids.next();
            names.add("📁  " + store.folderName(id));
            actions.add(new Runnable() { public void run() {
                List<String> in = store.folderApps(id);
                if (!in.contains(app)) in.add(app);
                fill(id, in);
            } });
        }
        Ui.menu(this, "Mover a una carpeta", names.toArray(new String[0]), actions.toArray(new Runnable[0]));
    }

    /** Guarda el contenido y saca esas apps sueltas del inicio y del dock. */
    private void fill(String id, List<String> in) {
        store.saveFolder(id, store.folderName(id), in);
        List<String> home = store.list("home"), bottom = store.list("dock");
        home.removeAll(in);
        bottom.removeAll(in);
        store.save("home", home);
        store.save("dock", bottom);
        build();
    }

    private void takeOut(String id, String app) {
        List<String> in = store.folderApps(id), home = store.list("home");
        in.remove(app);
        if (!home.contains(app)) home.add(app);
        store.saveFolder(id, store.folderName(id), in);
        store.save("home", home);
        build();
    }

    /** Lista con casillas para meter muchas apps de una vez. */
    private void chooseApps(final String id) {
        final List<String> before = store.folderApps(id);
        final List<String> chosen = new ArrayList<>(before);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final android.app.Dialog[] d = new android.app.Dialog[1];
        body.addView(Ui.pill(this, "Guardar", Ui.BLUE, 0xFFFFFFFF, new Runnable() {
            public void run() {
                d[0].dismiss();
                List<String> home = store.list("home");
                for (String app : before)
                    if (!chosen.contains(app) && !home.contains(app)) home.add(app);
                store.save("home", home);
                fill(id, chosen);
            }
        }));
        List<String> order = new ArrayList<>(before);
        order.retainAll(apps.keySet());
        for (String app : apps.keySet()) if (!order.contains(app)) order.add(app);
        for (final String app : order) {
            android.widget.CheckBox box = new android.widget.CheckBox(this);
            box.setText("   " + label(apps.get(app)));
            box.setTextSize(16);
            box.setTextColor(Ui.INK);
            box.setPadding(dp(8), dp(10), 0, dp(10));
            box.setChecked(chosen.contains(app));
            box.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(android.widget.CompoundButton b, boolean on) {
                    if (!on) chosen.remove(app);
                    else if (!chosen.contains(app)) chosen.add(app);
                }
            });
            body.addView(box, new LinearLayout.LayoutParams(-1, -2));
        }
        d[0] = Ui.sheet(this, "Apps de «" + store.folderName(id) + "»", body);
    }

    /** Lo que se está arrastrando. */
    private static final class Drag {
        View view;
        String key;
        boolean fromDock, moved, started;
        float x, y;
        int edge;
    }

    private boolean grab(View v, String key, boolean inDock) {
        if (drawer.getVisibility() == View.VISIBLE) return false;
        Drag d = new Drag();
        d.view = v;
        d.key = key;
        d.fromDock = inDock;
        if (!v.startDrag(null, new View.DragShadowBuilder(v), null, 0)) return false;
        held = d;
        v.setAlpha(.25f);
        return true;
    }

    /** Arrastrando contra un borde se pasa de página. */
    private final Runnable turn = new Runnable() {
        public void run() {
            if (held == null || held.edge == 0) return;
            int next = Math.max(0, Math.min(pages - 1, page + held.edge));
            if (next != page) {
                page = next;
                if (sliding != null) sliding.cancel();
                sliding = glide(position, page, 0, new ValueAnimator.AnimatorUpdateListener() {
                    public void onAnimationUpdate(ValueAnimator a) { show((Float) a.getAnimatedValue()); }
                });
            }
            grid.postDelayed(this, 750);
        }
    };

    private final View.OnDragListener dragging = new View.OnDragListener() {
        public boolean onDrag(View root, DragEvent e) {
            final Drag d = held;
            if (d == null) return false;
            int action = e.getAction();
            if (action == DragEvent.ACTION_DRAG_LOCATION) {
                if (!d.started) {
                    d.started = true;
                    d.x = e.getX();
                    d.y = e.getY();
                } else if (Math.hypot(e.getX() - d.x, e.getY() - d.y) > dp(16)) d.moved = true;
                int edge = e.getX() < dp(30) ? -1 : e.getX() > root.getWidth() - dp(30) ? 1 : 0;
                if (!d.moved) edge = 0;
                if (edge != d.edge) {
                    d.edge = edge;
                    grid.removeCallbacks(turn);
                    if (edge != 0) grid.postDelayed(turn, 550);
                }
            } else if (action == DragEvent.ACTION_DROP && d.moved) {
                drop(d, e.getX(), e.getY());
            } else if (action == DragEvent.ACTION_DRAG_ENDED) {
                grid.removeCallbacks(turn);
                held = null;
                d.view.setAlpha(1);
                // Soltar sin haber movido es lo mismo que mantener apretado: abre el menú.
                if (!d.moved) {
                    if (d.key.startsWith("folder:")) folderMenu(d.key, d.fromDock);
                    else appMenu(d.key, d.fromDock);
                }
            }
            return true;
        }
    };

    private void drop(Drag d, float x, float y) {
        final List<String> home = installed("home"), bottom = installed("dock");
        boolean toDock = y >= dock.getTop();
        List<String> from = d.fromDock ? bottom : home, to = toDock ? bottom : home;
        float column;
        int index;
        if (toDock) {
            column = x / ((float) dock.getWidth() / Math.max(1, to.size()));
            index = (int) column;
        } else {
            column = x / (grid.getWidth() / (float) COLUMNS);
            int row = (int) Math.max(0, Math.min(rows - 1, (y - grid.getTop()) / (grid.getHeight() / (float) rows)));
            index = page * rows * COLUMNS + row * COLUMNS + Math.min(COLUMNS - 1, (int) column);
        }
        float inside = column - (int) column;
        String target = index < to.size() ? to.get(index) : null;
        if (d.key.equals(target)) return;
        // En el medio de otro ícono: se juntan en una carpeta.
        if (target != null && !d.key.startsWith("folder:") && inside > .25f && inside < .75f) {
            List<String> in = new ArrayList<>();
            String id = target;
            if (target.startsWith("folder:")) {
                in = store.folderApps(id);
            } else {
                id = "folder:" + System.currentTimeMillis();
                to.set(index, id);
                in.add(target);
            }
            if (!in.contains(d.key)) in.add(d.key);
            from.remove(d.key);
            store.saveFolder(id, target.startsWith("folder:") ? store.folderName(id) : "Carpeta", in);
        } else {
            if (toDock && !d.fromDock && bottom.size() >= DOCK) {
                toast("El dock está lleno");
                return;
            }
            int at = Math.min(to.size(), index + (inside > .5f ? 1 : 0));
            int old = from.indexOf(d.key);
            if (from == to && old >= 0 && old < at) at--;
            from.remove(d.key);
            to.add(Math.max(0, Math.min(to.size(), at)), d.key);
        }
        store.save("home", home);
        store.save("dock", bottom);
        // Después del arrastre: rearmar ahora cortaría el aviso de que terminó.
        grid.post(new Runnable() { public void run() { build(); } });
    }

    private boolean isGame(ResolveInfo r) {
        ApplicationInfo info = r.activityInfo.applicationInfo;
        if ((info.flags & (1 << 25)) != 0) return true; // FLAG_IS_GAME
        try {
            return ApplicationInfo.class.getField("category").getInt(info) == 0; // CATEGORY_GAME
        } catch (NoSuchFieldException | IllegalAccessException e) { return false; }
    }

    /** Arma la carpeta Juegos y le suma los que se instalen después. Cada juego se mira una sola vez. */
    private void sortGames() {
        final String id = "folder:juegos";
        List<String> seen = store.list("seenGames"), fresh = new ArrayList<>();
        for (Map.Entry<String, ResolveInfo> e : apps.entrySet())
            if (!seen.contains(e.getKey()) && isGame(e.getValue())) fresh.add(e.getKey());
        if (fresh.isEmpty()) return;
        boolean first = seen.isEmpty(), exists = !store.folderName(id).isEmpty();
        seen.addAll(fresh);
        store.save("seenGames", seen);
        if (!first && !exists) return; // la deshizo: no insistir
        // Los que ya están en una carpeta del usuario se quedan donde están.
        java.util.Iterator<String> folders = store.folders().keys();
        while (folders.hasNext()) fresh.removeAll(store.folderApps("folder:" + folders.next()));
        if (fresh.isEmpty()) return;
        List<String> in = store.folderApps(id), home = store.list("home"), bottom = store.list("dock");
        in.addAll(fresh);
        home.removeAll(fresh);
        bottom.removeAll(fresh);
        if (!home.contains(id) && !bottom.contains(id)) home.add(0, id);
        store.saveFolder(id, exists ? store.folderName(id) : "Juegos", in);
        store.save("home", home);
        store.save("dock", bottom);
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
        final List<String> refs = Art.all(this);
        GridView g = new GridView(this);
        g.setNumColumns(4);
        g.setPadding(dp(12), dp(12), dp(12), dp(12));
        g.setVerticalSpacing(dp(8));
        LinearLayout holder = new LinearLayout(this);
        holder.addView(g, new LinearLayout.LayoutParams(-1,
                dp(64) * ((refs.size() + 3) / 4) + dp(8) * ((refs.size() + 3) / 4) + dp(24)));
        g.setAdapter(new BaseAdapter() {
            public int getCount() { return refs.size(); }
            public Object getItem(int i) { return refs.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View old, ViewGroup parent) {
                ImageView v = new ImageView(MainActivity.this);
                v.setImageBitmap(Art.icon(MainActivity.this, theme, null, "dibujo:" + refs.get(i), dp(60)));
                v.setLayoutParams(new GridView.LayoutParams(-1, dp(64)));
                return v;
            }
        });
        final android.app.Dialog d = Ui.sheet(this, "Dibujos", holder);
        g.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() { public void onItemClick(android.widget.AdapterView<?> a, View v, int i, long id) {
            d.dismiss();
            setIcon(key, "dibujo:" + refs.get(i));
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
        drawer = new Swipe(this, new Swipe.Listener() {
            public boolean wants(boolean vertical, float d) {
                return vertical && d > 0 && !all.canScrollVertically(-1);
            }
            public void drag(boolean vertical, float d) { reveal(1 - Math.max(0, d) / travel()); }
            public void release(boolean vertical, float d, float speed) {
                settle(!(speed > dp(600) || (d > travel() / 2 && speed > -dp(600))), speed);
            }
            public void hold() { }
        });
        drawer.setOrientation(LinearLayout.VERTICAL);
        drawer.setBackgroundColor((base & 0x00FFFFFF) | 0xF2000000);
        drawer.setVisibility(View.GONE);
        search = new EditText(this);
        search.setHint("Buscar app…");
        search.setSingleLine(true);
        search.setTextColor(text);
        search.setHintTextColor(text & 0x88FFFFFF);
        search.setBackground(Ui.box(this, 0xEEFFFFFF, 24));
        search.setTextColor(Ui.INK);
        search.setHintTextColor(Ui.SOFT);
        search.setTextSize(16);
        search.setPadding(dp(20), 0, dp(20), 0);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(48));
        sp.setMargins(dp(16), dp(10), dp(16), dp(8));
        drawer.addView(search, sp);
        GridView g = new GridView(this);
        all = g;
        g.setOverScrollMode(View.OVER_SCROLL_NEVER);
        g.setNumColumns(COLUMNS);
        g.setVerticalSpacing(dp(14));
        g.setPadding(0, dp(8), 0, dp(8));
        adapter = new Drawer();
        g.setAdapter(adapter);
        drawer.addView(g, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout bar = new LinearLayout(this);
        bar.setPadding(dp(12), dp(6), dp(12), dp(10));
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, -2, 1);
        half.setMargins(dp(4), 0, dp(4), 0);
        bar.addView(Ui.pill(this, "🎨  Mis temas", Ui.CARD, Ui.INK,
                new Runnable() { public void run() { openThemes(); } }), half);
        bar.addView(Ui.pill(this, "﹀  Cerrar", Ui.CARD, Ui.INK,
                new Runnable() { public void run() { closeDrawer(true); } }), new LinearLayout.LayoutParams(half));
        drawer.addView(bar, new LinearLayout.LayoutParams(-1, -2));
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

        public int getCount() { return keys.size(); }
        public Object getItem(int i) { return i; }
        public long getItemId(int i) { return i; }
        public View getView(int i, View old, ViewGroup parent) { return cell(keys.get(i), true, false); }
    }

    private void closeDrawer(boolean smooth) {
        if (drawer == null || drawer.getVisibility() != View.VISIBLE) return;
        search.setText("");
        if (smooth) settle(false, 0);
        else {
            if (opening != null) opening.cancel();
            reveal(0);
        }
    }

    private float travel() { return getResources().getDisplayMetrics().heightPixels * .45f; }

    /** 0 es el inicio y 1 el cajón abierto. */
    private void reveal(float p) {
        open = Math.max(0, Math.min(1, p));
        drawer.setVisibility(open > 0 ? View.VISIBLE : View.GONE);
        drawer.setAlpha(Math.min(1, open * 1.6f));
        drawer.setTranslationY((1 - open) * travel());
        home.setAlpha(1 - open);
        home.setScaleX(1 - .06f * open);
        home.setScaleY(1 - .06f * open);
    }

    private void settle(final boolean show, float speed) {
        if (opening != null) opening.cancel();
        opening = glide(open, show ? 1 : 0, Math.abs(speed) / travel(), new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) { reveal((Float) a.getAnimatedValue()); }
        });
    }

    /** Animación que frena suave; si el dedo venía rápido, dura menos. rate en recorridos por segundo. */
    private ValueAnimator glide(float from, float to, float rate, ValueAnimator.AnimatorUpdateListener step) {
        ValueAnimator a = ValueAnimator.ofFloat(from, to);
        long time = 360;
        if (rate > .5f) time = Math.max(160, Math.min(360, (long) (2600 * Math.abs(to - from) / rate)));
        a.setDuration(time);
        a.setInterpolator(new PathInterpolator(.22f, .9f, .28f, 1f));
        a.addUpdateListener(step);
        a.start();
        return a;
    }

    @Override public boolean wants(boolean vertical, float d) { return !vertical || d < 0; }

    @Override public void drag(boolean vertical, float d) {
        if (vertical) {
            if (opening != null) opening.cancel();
            reveal(-d / travel());
            return;
        }
        if (sliding != null) sliding.cancel();
        float at = page - d / grid.getWidth();
        // En las puntas ofrece resistencia.
        if (at < 0) at *= .25f;
        if (at > pages - 1) at = pages - 1 + (at - pages + 1) * .25f;
        show(at);
    }

    @Override public void release(boolean vertical, float d, float speed) {
        if (vertical) {
            settle(speed < -dp(600) || (-d > travel() / 3 && speed < dp(600)), speed);
            return;
        }
        int step = 0;
        if (Math.abs(speed) > dp(400)) step = speed < 0 ? 1 : -1;
        else if (Math.abs(d) > grid.getWidth() / 2f) step = d < 0 ? 1 : -1;
        page = Math.max(0, Math.min(pages - 1, page + step));
        if (sliding != null) sliding.cancel();
        sliding = glide(position, page, Math.abs(speed) / grid.getWidth(), new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) { show((Float) a.getAnimatedValue()); }
        });
    }

    private void up() {
        reveal(Math.max(open, .01f));
        settle(true, 0);
    }

    @Override public void hold() {
        Ui.menu(this, "Kiut Temas",
                new String[]{"🎨  Mis temas", "🏠  Elegir app de inicio", "📱  Todas las apps"},
                new Runnable[]{
                        new Runnable() { public void run() { openThemes(); } },
                        new Runnable() { public void run() { open(new Intent(Settings.ACTION_HOME_SETTINGS)); } },
                        new Runnable() { public void run() { up(); } }});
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
