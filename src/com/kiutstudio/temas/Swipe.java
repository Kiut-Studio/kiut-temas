package com.kiutstudio.temas;

import android.content.Context;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;

/** Contenedor que sigue el dedo: avisa cada arrastre y con qué velocidad se soltó. */
final class Swipe extends LinearLayout {
    interface Listener {
        /** ¿Me quedo con este arrastre? d es negativo hacia la izquierda o hacia arriba. */
        boolean wants(boolean vertical, float d);
        void drag(boolean vertical, float d);
        /** speed en píxeles por segundo, con el mismo signo que d. */
        void release(boolean vertical, float d, float speed);
        void hold();
    }

    private final Listener listener;
    private final GestureDetector holds;
    private final int slop;
    private VelocityTracker speed;
    private float x, y;
    private boolean dragging, vertical;

    Swipe(Context c, Listener l) {
        super(c);
        listener = l;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        holds = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override public void onLongPress(MotionEvent e) { listener.hold(); }
        });
    }

    /** Se mide en coordenadas de pantalla porque el contenedor puede estar moviéndose. */
    private void track(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            x = e.getRawX();
            y = e.getRawY();
            dragging = false;
            if (speed == null) speed = VelocityTracker.obtain();
            speed.clear();
        }
        if (speed == null) return;
        MotionEvent raw = MotionEvent.obtain(e);
        raw.setLocation(e.getRawX(), e.getRawY());
        speed.addMovement(raw);
        raw.recycle();
    }

    private void start(MotionEvent e) {
        float dx = e.getRawX() - x, dy = e.getRawY() - y;
        if (Math.max(Math.abs(dx), Math.abs(dy)) <= slop) return;
        boolean v = Math.abs(dy) > Math.abs(dx);
        if (!listener.wants(v, v ? dy : dx)) return;
        dragging = true;
        vertical = v;
        // El arrastre arranca desde acá, sin salto.
        x = e.getRawX();
        y = e.getRawY();
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        track(e);
        if (e.getActionMasked() == MotionEvent.ACTION_MOVE && !dragging) start(e);
        return dragging && e.getActionMasked() == MotionEvent.ACTION_MOVE;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a != MotionEvent.ACTION_DOWN) track(e);
        if (!dragging) holds.onTouchEvent(e);
        if (a == MotionEvent.ACTION_MOVE) {
            if (!dragging) start(e);
            if (dragging) listener.drag(vertical, vertical ? e.getRawY() - y : e.getRawX() - x);
        } else if ((a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) && dragging) {
            dragging = false;
            speed.computeCurrentVelocity(1000);
            float d = vertical ? e.getRawY() - y : e.getRawX() - x;
            float v = vertical ? speed.getYVelocity() : speed.getXVelocity();
            listener.release(vertical, d, a == MotionEvent.ACTION_UP ? v : 0);
        }
        return true;
    }
}
