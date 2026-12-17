package com.kiutstudio.temas;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Handler;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import android.view.View;
import java.util.Random;

/** Fondo animado: el fondo del tema actual con nieve que cae. Solo dibuja mientras se ve. */
public class SnowWallpaper extends WallpaperService {
    @Override public Engine onCreateEngine() { return new Snow(); }

    private final class Snow extends Engine implements Runnable {
        private static final int FLAKES = 110;
        private final Handler handler = new Handler();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[][] flakes = new float[FLAKES][5];
        private Bitmap base;
        private int w, h;
        private boolean visible;

        Snow() {
            Random r = new Random(3);
            for (float[] f : flakes)
                for (int i = 0; i < f.length; i++) f[i] = r.nextFloat();
        }

        /** Dibuja una sola vez el fondo del tema; la nieve va encima en cada cuadro. */
        private void render() {
            if (w == 0) return;
            Wallpaper view = new Wallpaper(SnowWallpaper.this);
            view.apply(new Store(SnowWallpaper.this).theme());
            view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            view.layout(0, 0, w, h);
            base = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            view.draw(new Canvas(base));
        }

        @Override public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            w = width;
            h = height;
            render();
            run();
        }

        @Override public void onVisibilityChanged(boolean now) {
            visible = now;
            if (now) { render(); run(); } else handler.removeCallbacks(this);
        }

        @Override public void onSurfaceDestroyed(SurfaceHolder holder) {
            visible = false;
            handler.removeCallbacks(this);
        }

        @Override public void run() {
            handler.removeCallbacks(this);
            if (base == null) return;
            SurfaceHolder holder = getSurfaceHolder();
            Canvas c = null;
            try {
                c = holder.getSurface().lockHardwareCanvas();
                c.drawBitmap(base, 0, 0, null);
                float t = SystemClock.elapsedRealtime() / 1000f;
                for (float[] f : flakes) {
                    float speed = .04f + f[2] * .07f;
                    float y = ((f[1] + t * speed) % 1f) * h * 1.04f - h * .02f;
                    float x = f[0] * w + (float) Math.sin(t * .8f + f[3] * 6.28f) * w * .015f;
                    p.setColor(((int) (140 + f[4] * 115) << 24) | 0xFFFFFF);
                    c.drawCircle(x, y, w * (.0025f + f[2] * .005f), p);
                }
            } catch (Exception e) {
                // La superficie puede desaparecer entre cuadros.
            } finally {
                if (c != null) holder.getSurface().unlockCanvasAndPost(c);
            }
            if (visible) handler.postDelayed(this, 33);
        }
    }
}
