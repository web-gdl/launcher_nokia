package org.retrolcd.launcher;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;

import java.util.ArrayList;

/**
 * Marcación en el LCD. Al pulsar Llamar se abre el marcador del sistema con el número
 * (ACTION_DIAL), así no hace falta el permiso CALL_PHONE.
 */
final class DialScreen extends Screen {
    private final StringBuilder num = new StringBuilder();
    private long lastStar;

    DialScreen(LcdView lcd) { super(lcd); }

    @Override void draw(Canvas c, float w, float h) {
        int ink = lcd.pal.ink;
        float size = num.length() > 12 ? 30 : 40;
        // Ajuste de línea desde abajo, alineado a la derecha, como en los teléfonos clásicos.
        ArrayList<String> lines = new ArrayList<>();
        String s = num.toString();
        while (!s.isEmpty()) {
            int n = Math.max(1, (int) Math.floor((w - 12) / lcd.measure("0", size)));
            int cut = Math.max(0, s.length() - n);
            lines.add(0, s.substring(cut));
            s = s.substring(0, cut);
        }
        float y = h - LcdView.SOFT_H - 14;
        for (int i = lines.size() - 1; i >= 0 && y > size; i--) {
            lcd.text(c, lines.get(i), w - 6, y, size, Paint.Align.RIGHT, ink);
            y -= size * 0.9f;
        }
    }

    @Override String softL() { return ""; }
    @Override String softC() { return "Llamar"; }
    @Override String softR() { return "Borrar"; }

    @Override boolean onKey(int k, boolean repeat) {
        if (Keys.isDigit(k)) { if (num.length() < 40) num.append(Keys.digit(k)); return true; }
        if (k == Keys.HASH) { num.append('#'); return true; }
        if (k == Keys.STAR) {
            long now = SystemClock.uptimeMillis();
            int last = num.length() - 1;
            // Pulsaciones seguidas de * alternan entre * y +.
            if (last >= 0 && now - lastStar < 1000 && (num.charAt(last) == '*' || num.charAt(last) == '+')) {
                num.setCharAt(last, num.charAt(last) == '*' ? '+' : '*');
            } else {
                num.append('*');
            }
            lastStar = now;
            return true;
        }
        switch (k) {
            case Keys.OK:
            case Keys.CALL:
                lcd.dial(num.toString());
                lcd.goHome();
                return true;
            case Keys.SOFT_R:
            case Keys.CLEAR:
            case Keys.BACK:
                if (num.length() > 0) num.setLength(repeat ? 0 : num.length() - 1);
                if (num.length() == 0) lcd.pop();
                return true;
            case Keys.END:
                lcd.goHome();
                return true;
            default:
                return true;
        }
    }
}
