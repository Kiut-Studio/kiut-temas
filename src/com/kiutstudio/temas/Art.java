package com.kiutstudio.temas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.media.ExifInterface;
import android.net.Uri;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Dibujos, fotos y armado de los íconos con marco. */
final class Art {
    static final String[] DRAWINGS = {"sofi", "sofi_hoodie", "dina", "dina_corre", "dina_calabaza",
            "dina_bruja", "dina_brujito", "dina_vampiro", "leandro", "cinthia", "deisy", "nora",
            "torta", "frutilla", "pancito", "calabaza", "kampito", "kampito_tropical", "kampito_verde"};

    static boolean light(int c) {
        return (299 * ((c >> 16) & 255) + 587 * ((c >> 8) & 255) + 114 * (c & 255)) / 1000 > 140;
    }

    static Bitmap drawing(Context c, String name) {
        return asset(c, "dibujos/" + name + ".webp");
    }

    static Bitmap asset(Context c, String path) {
        try (InputStream in = c.getAssets().open(path)) {
            return BitmapFactory.decodeStream(in);
        } catch (IOException e) { return null; }
    }

    private static final java.util.Map<String, Bitmap> CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    /** ref: nombre de un dibujo incluido, o "mio:ruta" para uno subido. Puede devolver null. */
    static Bitmap load(Context c, String ref) {
        if (ref == null || ref.isEmpty()) return null;
        Bitmap b = CACHE.get(ref);
        if (b == null) {
            b = ref.startsWith("mio:") ? BitmapFactory.decodeFile(ref.substring(4)) : drawing(c, ref);
            if (b != null) CACHE.put(ref, b);
        }
        return b;
    }

    private static File folder(Context c) {
        File f = new File(c.getFilesDir(), "dibujos");
        f.mkdirs();
        return f;
    }

    /** Primero los subidos (del más nuevo al más viejo) y después los incluidos. */
    static java.util.List<String> all(Context c) {
        java.util.List<String> out = new java.util.ArrayList<>();
        String[] mine = folder(c).list();
        if (mine != null) {
            java.util.Arrays.sort(mine, java.util.Collections.reverseOrder());
            for (String n : mine) out.add("mio:" + new File(folder(c), n).getPath());
        }
        java.util.Collections.addAll(out, DRAWINGS);
        return out;
    }

    /** Guarda una imagen de la galería como dibujo propio. Devuelve su ref o null. */
    static String addDrawing(Context c, Uri uri) {
        String path = importPhoto(c, uri, 1024);
        if (path == null) return null;
        File to = new File(folder(c), System.currentTimeMillis() + ".png");
        return new File(path).renameTo(to) ? "mio:" + to.getPath() : null;
    }

    static void remove(String ref) {
        CACHE.remove(ref);
        if (ref.startsWith("mio:")) new File(ref.substring(4)).delete();
    }

    /** Borra el papel: todo lo parecido al color de la esquina que esté conectado con el borde. */
    static boolean clearBackground(String ref) {
        Bitmap src = BitmapFactory.decodeFile(ref.substring(4));
        if (src == null) return false;
        int w = src.getWidth(), h = src.getHeight();
        int[] px = new int[w * h];
        src.getPixels(px, 0, w, 0, 0, w, h);
        int paper = px[0];
        if ((paper >>> 24) < 128) return true; // ya es transparente
        boolean[] seen = new boolean[w * h];
        int[] todo = new int[w * h];
        int n = 0;
        for (int i = 0; i < w * h; i++) {
            int x = i % w, y = i / w;
            if ((x == 0 || y == 0 || x == w - 1 || y == h - 1) && near(px[i], paper)) {
                seen[i] = true;
                todo[n++] = i;
            }
        }
        while (n > 0) {
            int i = todo[--n], x = i % w;
            px[i] = 0;
            int[] next = {x > 0 ? i - 1 : -1, x < w - 1 ? i + 1 : -1, i - w, i + w};
            for (int j : next)
                if (j >= 0 && j < w * h && !seen[j] && near(px[j], paper)) {
                    seen[j] = true;
                    todo[n++] = j;
                }
        }
        // Recorta el espacio vacío para que el dibujo se vea grande.
        int l = w, t = h, r = -1, b = -1;
        for (int i = 0; i < w * h; i++)
            if ((px[i] >>> 24) != 0) {
                l = Math.min(l, i % w);
                r = Math.max(r, i % w);
                t = Math.min(t, i / w);
                b = Math.max(b, i / w);
            }
        if (r < l) return false;
        Bitmap out = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
        out = Bitmap.createBitmap(out, l, t, r - l + 1, b - t + 1);
        try (OutputStream o = new FileOutputStream(ref.substring(4))) {
            out.compress(Bitmap.CompressFormat.PNG, 100, o);
        } catch (IOException e) { return false; }
        CACHE.remove(ref);
        return true;
    }

    private static boolean near(int a, int b) {
        return Math.abs(((a >> 16) & 255) - ((b >> 16) & 255)) + Math.abs(((a >> 8) & 255) - ((b >> 8) & 255))
                + Math.abs((a & 255) - (b & 255)) < 70;
    }

    /** El color más vivo y repetido de una imagen, para combinar marcos y reloj. */
    static int accent(Bitmap b) {
        Bitmap s = Bitmap.createScaledBitmap(b, 40, 40, true);
        float[] weight = new float[24], hsv = new float[3];
        for (int y = 0; y < 40; y++)
            for (int x = 0; x < 40; x++) {
                android.graphics.Color.colorToHSV(s.getPixel(x, y), hsv);
                if (hsv[1] > .25f && hsv[2] > .25f) weight[(int) (hsv[0] / 15) % 24] += hsv[1] * hsv[2];
            }
        int best = 0;
        for (int i = 1; i < 24; i++) if (weight[i] > weight[best]) best = i;
        if (weight[best] == 0) return 0xFFC83746;
        return android.graphics.Color.HSVToColor(new float[]{best * 15 + 7.5f, .7f, .78f});
    }

    /** Encaja el dibujo dentro de la caja sin deformarlo. */
    static void fit(Canvas cv, Bitmap b, RectF box, Paint p) {
        float k = Math.min(box.width() / b.getWidth(), box.height() / b.getHeight());
        float w = b.getWidth() * k / 2, h = b.getHeight() * k / 2;
        cv.drawBitmap(b, null, new RectF(box.centerX() - w, box.centerY() - h, box.centerX() + w, box.centerY() + h), p);
    }

    /** Copia una foto de la galería adentro de la app, achicada. Devuelve la ruta o null. */
    static String importPhoto(Context c, Uri uri, int maxSide) {
        try {
            File raw = new File(c.getCacheDir(), "raw");
            try (InputStream in = c.getContentResolver().openInputStream(uri);
                 OutputStream out = new FileOutputStream(raw)) {
                byte[] buf = new byte[65536];
                for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            }
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(raw.getPath(), o);
            o.inSampleSize = 1;
            while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > maxSide) o.inSampleSize *= 2;
            o.inJustDecodeBounds = false;
            Bitmap b = BitmapFactory.decodeFile(raw.getPath(), o);
            raw.delete();
            if (b == null) return null;
            Matrix m = new Matrix();
            // La orientación se lee del original, antes de volver a guardar.
            try (InputStream in = c.getContentResolver().openInputStream(uri)) {
                File tmp = new File(c.getCacheDir(), "exif");
                try (OutputStream out = new FileOutputStream(tmp)) {
                    byte[] buf = new byte[65536];
                    for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
                }
                int r = new ExifInterface(tmp.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
                if (r == ExifInterface.ORIENTATION_ROTATE_90) m.postRotate(90);
                if (r == ExifInterface.ORIENTATION_ROTATE_180) m.postRotate(180);
                if (r == ExifInterface.ORIENTATION_ROTATE_270) m.postRotate(270);
                tmp.delete();
            }
            b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
            File f = new File(c.getFilesDir(), "foto" + System.currentTimeMillis() + ".png");
            try (OutputStream out = new FileOutputStream(f)) {
                b.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
            return f.getPath();
        } catch (IOException | RuntimeException e) { return null; }
    }

    /** Ícono con el marco del tema. source: null (original), "dibujo:x" o "foto:ruta". */
    static Bitmap icon(Context c, JSONObject theme, Drawable original, String source, int size) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        String frame = theme.optString("frame", "redondo");
        float s = size, pad = s * .05f;
        RectF box = new RectF(pad, pad, s - pad, s - pad);
        float radius = frame.equals("circulo") ? s / 2 : s * .28f;
        Bitmap own = load(c, theme.optString("frameImage"));
        if (own != null) fit(cv, own, new RectF(0, 0, s, s), p);
        boolean framed = own == null && !frame.equals("ninguno");
        if (framed && theme.optString("style").equals("gato")) { // orejitas
            p.setColor(theme.optInt("frameColor", 0xFFC83746));
            for (int side = 0; side < 2; side++) {
                float x = side == 0 ? pad : s - pad, to = side == 0 ? 1 : -1;
                Path ear = new Path();
                ear.moveTo(x, s * .42f);
                ear.lineTo(x + to * s * .08f, 0);
                ear.lineTo(x + to * s * .38f, s * .14f);
                ear.close();
                cv.drawPath(ear, p);
            }
        }
        if (framed) {
            p.setColor(0xFFFFFFFF);
            // Con borde dibujado el fondo blanco va más adentro, para que no asome por fuera.
            if (Bordes.has(frame)) cv.drawRoundRect(new RectF(s * .1f, s * .1f, s * .9f, s * .9f), s * .2f, s * .2f, p);
            else cv.drawRoundRect(box, radius, radius, p);
        }
        float in = own != null || framed && Bordes.has(frame) ? s * .2f : framed ? s * .17f : s * .05f;
        RectF art = new RectF(in, in, s - in, s - in);
        Bitmap b = null;
        boolean crop = false;
        if (source != null && source.startsWith("dibujo:")) b = load(c, source.substring(7));
        if (source != null && source.startsWith("foto:")) {
            b = BitmapFactory.decodeFile(source.substring(5));
            crop = true;
        }
        if (b != null && crop) {
            float side = art.width(), k = side / Math.min(b.getWidth(), b.getHeight());
            BitmapShader sh = new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            Matrix m = new Matrix();
            m.setScale(k, k);
            m.postTranslate(art.centerX() - b.getWidth() * k / 2, art.centerY() - b.getHeight() * k / 2);
            sh.setLocalMatrix(m);
            p.setShader(sh);
            cv.drawCircle(art.centerX(), art.centerY(), side / 2, p);
            p.setShader(null);
        } else if (b != null) {
            float k = Math.min(art.width() / b.getWidth(), art.height() / b.getHeight());
            float w = b.getWidth() * k, h = b.getHeight() * k;
            cv.drawBitmap(b, null, new RectF((s - w) / 2, (s - h) / 2, (s + w) / 2, (s + h) / 2), p);
        } else if (original != null) {
            cv.save();
            if (framed || own != null) {
                Path clip = new Path();
                clip.addCircle(s / 2, s / 2, art.width() / 2, Path.Direction.CW);
                cv.clipPath(clip);
            }
            original.setBounds((int) art.left, (int) art.top, (int) art.right, (int) art.bottom);
            original.draw(cv);
            cv.restore();
        }
        if (framed && Bordes.has(frame)) Bordes.draw(c, cv, frame, s);
        else if (framed) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * .045f);
            p.setColor(theme.optInt("frameColor", 0xFFC83746));
            cv.drawRoundRect(box, radius, radius, p);
            p.setStyle(Paint.Style.FILL);
        }
        Bitmap sticker = load(c, theme.optString("sticker"));
        if (sticker != null) fit(cv, sticker, new RectF(0, 0, s * .4f, s * .4f), p);
        else if (theme.optBoolean("navidad") && !Bordes.has(frame)) {
            p.setColor(0xFF468C5A);
            cv.drawOval(new RectF(0, s * .04f, s * .22f, s * .16f), p);
            cv.drawOval(new RectF(s * .18f, 0, s * .40f, s * .11f), p);
            p.setColor(0xFFE03C4B);
            cv.drawCircle(s * .19f, s * .15f, s * .065f, p);
        }
        return out;
    }
}
