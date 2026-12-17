package com.kiutstudio.temas;

import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;

/** Bordes navideños de los íconos. */
final class Bordes {
    static final String[] IDS = {"baston", "luces", "acebo", "nieve", "regalo"};
    static final String[] NAMES = {"🍭 Bastón", "💡 Luces", "🌿 Acebo", "❄ Nieve", "🎁 Regalo"};
    private static final int RED = 0xFFE34B55, GREEN = 0xFF3F8F5A, GOLD = 0xFFFFC83C;

    static boolean has(String id) { return java.util.Arrays.asList(IDS).contains(id); }

    static void draw(Canvas c, String id, RectF box, float radius, float s) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Path path = new Path();
        path.addRoundRect(box, radius, radius, Path.Direction.CW);
        if (id.equals("baston")) {
            line(c, p, path, 0xFFFFFFFF, s * .085f);
            p.setPathEffect(new DashPathEffect(new float[]{s * .09f, s * .09f}, 0));
            line(c, p, path, RED, s * .085f);
        } else if (id.equals("luces")) {
            line(c, p, path, GREEN, s * .03f);
            int[] colors = {0xFFFF6B6B, GOLD, 0xFF6FD08C, 0xFF7FB2FF};
            p.setStyle(Paint.Style.FILL);
            around(c, p, path, 14, s * .052f, colors);
        } else if (id.equals("acebo")) {
            line(c, p, path, GREEN, s * .05f);
            PathMeasure m = new PathMeasure(path, true);
            float[] at = new float[2], way = new float[2];
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 18; i++) { // hojitas alternadas hacia un lado y el otro
                m.getPosTan(m.getLength() * i / 18, at, way);
                c.save();
                c.translate(at[0], at[1]);
                c.rotate((float) Math.toDegrees(Math.atan2(way[1], way[0])) + (i % 2 == 0 ? 30 : -30));
                p.setColor(i % 2 == 0 ? GREEN : 0xFF5BAA6E);
                c.drawOval(new RectF(-s * .075f, -s * .033f, s * .075f, s * .033f), p);
                c.restore();
            }
            p.setColor(RED);
            float x = box.left + s * .12f, y = box.top + s * .08f;
            c.drawCircle(x, y, s * .055f, p);
            c.drawCircle(x + s * .09f, y - s * .025f, s * .055f, p);
            c.drawCircle(x + s * .05f, y + s * .055f, s * .055f, p);
        } else if (id.equals("nieve")) {
            line(c, p, path, 0xFF9CCBF5, s * .055f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFFFFF);
            // Nieve acumulada arriba y algunos copos alrededor.
            float[][] heap = {{.12f, .13f, .07f}, {.22f, .085f, .085f}, {.36f, .07f, .075f}, {.50f, .06f, .095f},
                    {.65f, .07f, .072f}, {.78f, .085f, .085f}, {.88f, .13f, .068f}};
            for (float[] h : heap) c.drawCircle(h[0] * s, h[1] * s, h[2] * s, p);
            around(c, p, path, 11, s * .022f, new int[]{0xFFFFFFFF});
        } else if (id.equals("regalo")) {
            line(c, p, path, RED, s * .065f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(GOLD);
            float x = s / 2, y = box.top + s * .03f;
            for (int side = -1; side <= 1; side += 2) { // moño
                Path bow = new Path();
                bow.moveTo(x, y);
                bow.cubicTo(x + side * s * .12f, y - s * .14f, x + side * s * .30f, y - s * .06f, x + side * s * .22f, y + s * .05f);
                bow.cubicTo(x + side * s * .15f, y + s * .09f, x + side * s * .06f, y + s * .03f, x, y);
                c.drawPath(bow, p);
            }
            c.drawCircle(x, y, s * .05f, p);
        }
    }

    private static void line(Canvas c, Paint p, Path path, int color, float width) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setColor(color);
        c.drawPath(path, p);
    }

    private static void around(Canvas c, Paint p, Path path, int n, float r, int[] colors) {
        PathMeasure m = new PathMeasure(path, true);
        float[] at = new float[2];
        for (int i = 0; i < n; i++) {
            m.getPosTan(m.getLength() * (i + .5f) / n, at, null);
            p.setColor(colors[i % colors.length]);
            c.drawCircle(at[0], at[1], r, p);
        }
    }
}
