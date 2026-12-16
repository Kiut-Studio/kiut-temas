package com.kiutstudio.temas;

import android.app.Activity;
import android.app.Dialog;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Mini tutorial de pasos cortos en una hoja inferior. */
final class Tutorial {
    private static final String[][] STEPS = {
            {"👋", "¡Hola!", "Kiut Temas es tu pantalla de inicio, con tus dibujos. Deslizá a los lados para ver más apps y hacia arriba para abrir el cajón."},
            {"🏠", "Ponela como inicio", "En Mis temas tocá «Usar como pantalla de inicio». Podés volver al inicio de tu teléfono cuando quieras, desde el mismo botón."},
            {"🎨", "Armá tu tema", "El botón Mis temas está abajo en el cajón. Tocá una tarjeta para usar ese tema. «Duplicar» hace una copia para cambiar sin perder el original. Todo se guarda solo."},
            {"✏️", "Tus dibujos", "En «Mis dibujos» tocá Subir y quitale el fondo de papel. Después elegilo en Marco, Adornos o Personaje."},
            {"👆", "Cada app", "Mantené apretada una app y arrastrala. Soltala encima de otra para hacer una carpeta. Si la soltás sin moverla, se abre el menú. Los juegos se juntan solos."},
            {"⏳", "Widgets", "En Mis temas podés cambiar el reloj y prender hasta dos widgets. Mantené apretado un widget para configurarlo o quitarlo."},
            {"📤", "Compartí", "«Compartir este tema» lo manda por WhatsApp. El otro lo abre con «Abrir un tema recibido»."},
    };

    static void show(Activity a) { step(a, 0); }

    private static void step(final Activity a, final int i) {
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        TextView icon = Ui.text(a, STEPS[i][0], 46, Ui.INK, false);
        icon.setGravity(Gravity.CENTER);
        body.addView(icon, new LinearLayout.LayoutParams(-1, -2));
        TextView info = Ui.text(a, STEPS[i][2], 16, Ui.INK, false);
        info.setPadding(Ui.dp(a, 8), Ui.dp(a, 10), Ui.dp(a, 8), Ui.dp(a, 18));
        body.addView(info);
        final Dialog[] d = new Dialog[1];
        LinearLayout row = new LinearLayout(a);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.setMargins(Ui.dp(a, 4), 0, Ui.dp(a, 4), 0);
        row.addView(Ui.pill(a, i == 0 ? "Saltar" : "Atrás", Ui.GRAY, Ui.INK, new Runnable() {
            public void run() {
                d[0].dismiss();
                if (i > 0) step(a, i - 1);
            }
        }), p);
        final boolean last = i == STEPS.length - 1;
        row.addView(Ui.pill(a, last ? "¡Listo!" : "Siguiente", Ui.BLUE, 0xFFFFFFFF, new Runnable() {
            public void run() {
                d[0].dismiss();
                if (!last) step(a, i + 1);
            }
        }), new LinearLayout.LayoutParams(p));
        body.addView(row);
        d[0] = Ui.sheet(a, STEPS[i][1] + "   " + (i + 1) + "/" + STEPS.length, body);
    }
}
