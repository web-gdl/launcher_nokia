package org.retrolcd.launcher;

import android.graphics.Canvas;
import android.graphics.Paint;

import java.util.ArrayList;

/** Texto largo con ajuste de línea y desplazamiento. */
final class TextScreen extends Screen {
    private final String title, body;
    private final ArrayList<String> lines = new ArrayList<>();
    private int first;
    private float dragAcc, wrappedFor = -1;
    private static final float LINE = 18f;

    TextScreen(LcdView lcd, String title, String body) {
        super(lcd);
        this.title = title;
        this.body = body;
    }

    private void wrap(float w) {
        if (wrappedFor == w) return;
        wrappedFor = w;
        lines.clear();
        for (String para : body.split("\n", -1)) {
            String line = "";
            for (String word : para.split(" ")) {
                String t = line.isEmpty() ? word : line + " " + word;
                if (lcd.measure(t, 18) > w - 10 && !line.isEmpty()) { lines.add(line); line = word; }
                else line = t;
            }
            lines.add(line);
        }
    }

    private int rows(float h) { return (int) ((h - LcdView.TITLE_H - LcdView.SOFT_H - 4) / LINE); }

    @Override void draw(Canvas c, float w, float h) {
        wrap(w);
        lcd.title(c, title);
        int rows = rows(h);
        first = Math.max(0, Math.min(first, lines.size() - rows));
        for (int i = 0; i < rows && first + i < lines.size(); i++) {
            lcd.text(c, lines.get(first + i), 5, LcdView.TITLE_H + 16 + i * LINE, 18, Paint.Align.LEFT, lcd.pal.ink);
        }
    }

    @Override String softR() { return "Atrás"; }

    @Override boolean onKey(int k, boolean repeat) {
        if (k == Keys.UP) { first = Math.max(0, first - 1); return true; }
        if (k == Keys.DOWN) { first++; return true; }
        if (k == Keys.SOFT_R || k == Keys.OK) { lcd.pop(); return true; }
        return false;
    }

    @Override void onDrag(float dy, float w, float h) {
        dragAcc += dy;
        while (dragAcc >= LINE) { dragAcc -= LINE; first++; }
        while (dragAcc <= -LINE) { dragAcc += LINE; first = Math.max(0, first - 1); }
    }
}
