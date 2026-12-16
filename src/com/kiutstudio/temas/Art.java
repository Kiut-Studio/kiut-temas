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
        try (InputStream in = c.getAssets().open("dibujos/" + name + ".webp")) {
            return BitmapFactory.decodeStream(in);
        } catch (IOException e) { return null; }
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
        boolean framed = !frame.equals("ninguno");
        if (framed) {
            p.setColor(0xFFFFFFFF);
            cv.drawRoundRect(box, radius, radius, p);
        }
        float in = framed ? s * .17f : s * .05f;
        RectF art = new RectF(in, in, s - in, s - in);
        Bitmap b = null;
        boolean crop = false;
        if (source != null && source.startsWith("dibujo:")) b = drawing(c, source.substring(7));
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
            if (framed) {
                Path clip = new Path();
                clip.addCircle(s / 2, s / 2, art.width() / 2, Path.Direction.CW);
                cv.clipPath(clip);
            }
            original.setBounds((int) art.left, (int) art.top, (int) art.right, (int) art.bottom);
            original.draw(cv);
            cv.restore();
        }
        if (framed) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * .045f);
            p.setColor(theme.optInt("frameColor", 0xFFC83746));
            cv.drawRoundRect(box, radius, radius, p);
            p.setStyle(Paint.Style.FILL);
        }
        if (theme.optBoolean("navidad")) {
            p.setColor(0xFF468C5A);
            cv.drawOval(new RectF(0, s * .04f, s * .22f, s * .16f), p);
            cv.drawOval(new RectF(s * .18f, 0, s * .40f, s * .11f), p);
            p.setColor(0xFFE03C4B);
            cv.drawCircle(s * .19f, s * .15f, s * .065f, p);
        }
        return out;
    }
}
