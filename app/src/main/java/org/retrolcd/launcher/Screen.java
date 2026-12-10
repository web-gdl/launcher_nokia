package org.retrolcd.launcher;

import android.graphics.Canvas;

/** Una pantalla del LCD. Coordenadas lógicas: 240 de ancho, alto variable. */
abstract class Screen {
    final LcdView lcd;

    Screen(LcdView lcd) { this.lcd = lcd; }

    abstract void draw(Canvas c, float w, float h);

    /** @return true si la tecla se consumió. */
    boolean onKey(int key, boolean repeat) { return false; }

    void onTap(float x, float y, float w, float h) {}
    void onLongTap(float x, float y, float w, float h) {}
    void onDrag(float dy, float w, float h) {}
    void onSwipe(int dirKey) {}

    String softL() { return ""; }
    String softC() { return ""; }
    String softR() { return ""; }

    void onShow() {}
    void onHide() {}
    /** El reloj, la batería o la lista de apps cambiaron. */
    void onRefresh() {}
}
