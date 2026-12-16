package com.kiutstudio.temas;

import android.content.Context;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;

/** Contenedor del inicio: deslizar a los lados o hacia arriba, y mantener apretado en un hueco. */
final class Swipe extends LinearLayout {
    interface Listener {
        void side(int step);
        void up();
        void hold();
    }

    private final Listener listener;
    private final GestureDetector holds;
    private final int slop;
    private float x, y;

    Swipe(Context c, Listener l) {
        super(c);
        listener = l;
        slop = ViewConfiguration.get(c).getScaledTouchSlop() * 2;
        holds = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override public void onLongPress(MotionEvent e) { listener.hold(); }
        });
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            x = e.getX();
            y = e.getY();
        }
        return e.getActionMasked() == MotionEvent.ACTION_MOVE
                && (Math.abs(e.getX() - x) > slop || y - e.getY() > slop);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        holds.onTouchEvent(e);
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            x = e.getX();
            y = e.getY();
        } else if (e.getActionMasked() == MotionEvent.ACTION_UP) {
            float dx = e.getX() - x, dy = e.getY() - y;
            if (Math.abs(dx) > slop * 2 && Math.abs(dx) > Math.abs(dy)) listener.side(dx < 0 ? 1 : -1);
            else if (-dy > slop * 2) listener.up();
        }
        return true;
    }
}
