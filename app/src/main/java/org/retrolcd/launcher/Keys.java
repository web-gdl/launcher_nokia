package org.retrolcd.launcher;

import android.view.KeyEvent;

/** Teclas lógicas del teléfono retro. Tanto el teclado físico como el de pantalla se traducen a estas. */
final class Keys {
    static final int NONE = 0, SOFT_L = 1, SOFT_R = 2, OK = 3, UP = 4, DOWN = 5, LEFT = 6, RIGHT = 7,
            CALL = 8, END = 9, STAR = 10, HASH = 11, CLEAR = 12, BACK = 13, DIGIT0 = 20;

    private Keys() {}

    static boolean isDigit(int k) { return k >= DIGIT0 && k <= DIGIT0 + 9; }
    static int digit(int k) { return k - DIGIT0; }
    static boolean isDirection(int k) { return k == UP || k == DOWN || k == LEFT || k == RIGHT; }

    static int fromKeyEvent(int code) {
        if (code >= KeyEvent.KEYCODE_0 && code <= KeyEvent.KEYCODE_9) return DIGIT0 + (code - KeyEvent.KEYCODE_0);
        if (code >= KeyEvent.KEYCODE_NUMPAD_0 && code <= KeyEvent.KEYCODE_NUMPAD_9) return DIGIT0 + (code - KeyEvent.KEYCODE_NUMPAD_0);
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_UP: return UP;
            case KeyEvent.KEYCODE_DPAD_DOWN: return DOWN;
            case KeyEvent.KEYCODE_DPAD_LEFT: return LEFT;
            case KeyEvent.KEYCODE_DPAD_RIGHT: return RIGHT;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER: return OK;
            case KeyEvent.KEYCODE_SOFT_LEFT:
            case KeyEvent.KEYCODE_MENU: return SOFT_L;
            case KeyEvent.KEYCODE_SOFT_RIGHT: return SOFT_R;
            case KeyEvent.KEYCODE_CALL: return CALL;
            case KeyEvent.KEYCODE_ENDCALL: return END;
            case KeyEvent.KEYCODE_STAR:
            case KeyEvent.KEYCODE_NUMPAD_MULTIPLY: return STAR;
            case KeyEvent.KEYCODE_POUND: return HASH;
            case KeyEvent.KEYCODE_DEL:
            case KeyEvent.KEYCODE_CLEAR: return CLEAR;
            case KeyEvent.KEYCODE_BACK:
            case KeyEvent.KEYCODE_ESCAPE: return BACK;
            default: return NONE;
        }
    }
}
