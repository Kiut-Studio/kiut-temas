package com.kiutstudio.temas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import org.json.JSONObject;
import java.util.Random;

/** Fondo del tema: color, nubes o foto, con personaje y adornos. */
final class Wallpaper extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private JSONObject theme = new JSONObject();
    private Bitmap photo, clouds, mascot, pattern;

    Wallpaper(Context c) { super(c); }

    void apply(JSONObject t) {
        theme = t;
        String bg = t.optString("bg");
        photo = bg.equals("foto") ? BitmapFactory.decodeFile(t.optString("photo")) : null;
        if (java.util.Arrays.asList("nochebuena", "nubecitas", "gatito", "monos", "globo", "gata").contains(bg))
            photo = Art.asset(getContext(), "fondos/" + bg + ".webp");
        clouds = bg.equals("nubes") ? Art.load(getContext(), "nubes") : null;
        pattern = bg.equals("patron") ? Art.load(getContext(), t.optString("pattern", "frutilla")) : null;
        String m = t.optString("mascot");
        mascot = Art.load(getContext(), m);
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        c.drawColor(theme.optInt("color", 0xFFFFF4EE));
        if (photo != null) {
            float k = Math.max((float) w / photo.getWidth(), (float) h / photo.getHeight());
            float pw = photo.getWidth() * k, ph = photo.getHeight() * k;
            c.drawBitmap(photo, null, new RectF((w - pw) / 2, (h - ph) / 2, (w + pw) / 2, (h + ph) / 2), p);
        }
        if (clouds != null) {
            float k = w * .66f / clouds.getWidth();
            c.save();
            c.scale(k, k);
            Paint tile = new Paint(Paint.FILTER_BITMAP_FLAG);
            tile.setShader(new BitmapShader(clouds, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
            tile.setAlpha(90);
            c.drawRect(0, 0, w / k, h / k, tile);
            c.restore();
        }
        if (pattern != null) {
            // Dibujo repetido en filas alternadas, suave para que se lean las letras.
            float side = w * .13f, gap = w * .25f;
            p.setAlpha(70);
            for (int row = 0; row * gap < h; row++)
                for (float x = (row % 2) * gap / 2; x < w; x += gap)
                    Art.fit(c, pattern, new RectF(x, row * gap + side * .3f, x + side, row * gap + side * 1.3f), p);
            p.setAlpha(255);
        }
        if (bg().equals("globo") && photo != null) globe(c, w, h);
        // La bola de nieve y la gata ya traen sus personajes y adornos.
        if (bg().equals("globo") || bg().equals("gata")) return;
        if (mascot != null) {
            float zoom = theme.optInt("size", 100) / 100f;
            float k = zoom * Math.min(w * .6f / mascot.getWidth(), h * .26f / mascot.getHeight());
            float mw = mascot.getWidth() * k, mh = mascot.getHeight() * k;
            float bottom = h * theme.optInt("height", 85) / 100f;
            c.drawBitmap(mascot, null, new RectF((w - mw) / 2, bottom - mh, (w + mw) / 2, bottom), p);
        }
        if (theme.optBoolean("navidad")) christmas(c, w, h);
    }

    /** Personajes elegidos, sus gorritos y los nombres; en las medidas del dibujo (720x1600). */
    private void globe(Canvas c, int w, int h) {
        float k = Math.max(w / 720f, h / 1600f);
        c.save();
        c.translate((w - 720 * k) / 2, (h - 1600 * k) / 2);
        c.scale(k, k);
        String left = theme.optString("globo1", "sofi"), right = theme.optString("globo2", "leandro");
        boolean two = !left.isEmpty() && !right.isEmpty();
        if (!left.isEmpty()) character(c, left, two ? new RectF(90, 850, 355, 1225) : new RectF(170, 810, 550, 1230));
        if (!right.isEmpty()) character(c, right, two ? new RectF(360, 850, 640, 1225) : new RectF(170, 810, 550, 1230));
        String a = name(left), b = name(right);
        boolean known = (left.isEmpty() || a != null) && (right.isEmpty() || b != null) && (a != null || b != null);
        String text = !known ? "Feliz Navidad" : a == null ? b : b == null ? a : a + " y " + b;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        p.setTypeface(Ui.font(getContext(), true));
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(38);
        c.drawText(text, 360, 1398, p);
        c.restore();
    }

    private static String name(String ref) {
        if (ref.startsWith("sofi")) return "Sofi";
        if (ref.startsWith("dina")) return "Dina";
        if (ref.equals("leandro")) return "Leandro";
        if (ref.equals("cinthia")) return "Cinthia";
        if (ref.equals("deisy")) return "Deisy";
        if (ref.equals("nora")) return "Nora";
        return null;
    }

    private void character(Canvas c, String ref, RectF box) {
        Bitmap b = Art.load(getContext(), ref);
        if (b == null) return;
        float k = Math.min(box.width() / b.getWidth(), box.height() / b.getHeight());
        float bw = b.getWidth() * k, bh = b.getHeight() * k;
        float x = box.centerX() - bw / 2, y = box.bottom - bh;
        c.drawBitmap(b, null, new RectF(x, y, x + bw, box.bottom), p);
        // Dónde va el gorrito en cada dibujo: x, y, ancho (fracciones) e inclinación.
        float[] at = hatFor(ref);
        if (at != null) hat(c, x + bw * at[0], y + bh * at[1], bw * at[2], at[3]);
    }

    private static float[] hatFor(String ref) {
        if (ref.equals("sofi")) return new float[]{.66f, .22f, .43f, 18};
        if (ref.equals("sofi_hoodie")) return new float[]{.56f, .10f, .48f, 14};
        if (ref.equals("leandro")) return new float[]{.50f, .13f, .53f, -10};
        if (ref.equals("cinthia")) return new float[]{.52f, .09f, .55f, 12};
        if (ref.equals("deisy")) return new float[]{.54f, .08f, .50f, 10};
        if (ref.equals("nora")) return new float[]{.50f, .09f, .50f, 14};
        if (ref.equals("dina")) return new float[]{.815f, .215f, .18f, 16};
        if (ref.equals("dina_corre")) return new float[]{.77f, .19f, .28f, 8};
        if (ref.equals("dina_calabaza")) return new float[]{.71f, .15f, .20f, 14};
        if (ref.equals("dina_vampiro")) return new float[]{.73f, .14f, .30f, 8};
        return null;
    }

    private void hat(Canvas c, float x, float y, float width, float turn) {
        c.save();
        c.translate(x, y);
        c.rotate(turn);
        c.scale(width / 100, width / 100);
        Path cone = new Path();
        cone.moveTo(-44, 0);
        cone.cubicTo(-30, -55, 10, -85, 52, -52);
        cone.lineTo(62, -22);
        cone.lineTo(40, -32);
        cone.lineTo(46, 0);
        cone.close();
        shape(c, cone, 0xFFE34B55);
        Path trim = new Path();
        trim.addRoundRect(new RectF(-52, -9, 52, 15), 12, 12, Path.Direction.CW);
        shape(c, trim, 0xFFFFFFFF);
        Path pom = new Path();
        pom.addCircle(62, -18, 14, Path.Direction.CW);
        shape(c, pom, 0xFFFFFFFF);
        c.restore();
    }

    private void shape(Canvas c, Path path, int fill) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(fill);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(0xFF4A2F2A);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);
    }

    private String bg() { return theme.optString("bg"); }

    private void christmas(Canvas c, int w, int h) {
        Random r = new Random(4);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        for (int i = 0; i < 90; i++)
            c.drawCircle(r.nextInt(w + 1), r.nextInt(h + 1), w * (.004f + r.nextFloat() * .006f), p);
        float span = w / 3f, sag = w * .045f, y0 = w * .015f;
        Path wire = new Path();
        wire.moveTo(0, y0);
        for (int i = 0; i < 3; i++) wire.quadTo(i * span + span / 2, y0 + sag * 2, (i + 1) * span, y0);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w * .007f);
        p.setColor(0xFF3C6E46);
        c.drawPath(wire, p);
        p.setStyle(Paint.Style.FILL);
        int[] colors = {0xFFE04650, 0xFFFFC83C, 0xFF50A064};
        for (int i = 0; i < 15; i++) {
            float t = (i % 5 + .5f) / 5, x = (i / 5) * span + t * span, y = y0 + 4 * sag * t * (1 - t);
            p.setColor(colors[i % 3]);
            c.drawOval(new RectF(x - w * .012f, y, x + w * .012f, y + w * .032f), p);
        }
    }
}
