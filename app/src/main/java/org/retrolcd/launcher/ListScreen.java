package org.retrolcd.launcher;

import android.graphics.Canvas;
import android.graphics.Paint;

import java.util.ArrayList;
import java.util.List;

/** Lista navegable estilo menú de teléfono clásico. */
class ListScreen extends Screen {
    interface Val { String get(); }
    interface Act { void run(Item it, int index); }

    static final class Item {
        final String label;
        Val value;
        Runnable action;
        AppRepo.App app;
        String[] glyph;

        Item(String label, Runnable action) { this.label = label; this.action = action; }
        Item value(Val v) { value = v; return this; }
        Item glyph(String[] g) { glyph = g; return this; }
        Item app(AppRepo.App a) { app = a; return this; }
    }

    static final float ROW = 20f;

    String title;
    final List<Item> items = new ArrayList<>();
    int sel, first;
    private float dragAcc;
    /** Tecla izquierda opcional (p. ej. "Opciones"). */
    String leftLabel = "";
    Act leftAction;
    /** Si es true, las teclas 1-9 eligen directamente la opción n. */
    boolean digitShortcuts = true;

    ListScreen(LcdView lcd, String title) {
        super(lcd);
        this.title = title;
    }

    ListScreen add(Item it) { items.add(it); return this; }

    int rows(float h) { return Math.max(1, (int) ((h - LcdView.TITLE_H - LcdView.SOFT_H - 2) / ROW)); }

    String header() { return title; }

    @Override void draw(Canvas c, float w, float h) {
        int ink = lcd.pal.ink, bg = lcd.pal.bg;
        lcd.title(c, header());
        int n = items.size();
        if (n == 0) {
            lcd.text(c, emptyText(), w / 2, LcdView.TITLE_H + 30, 20, Paint.Align.CENTER, ink);
            return;
        }
        if (sel >= n) sel = n - 1;
        if (sel < 0) sel = 0;
        int rows = rows(h);
        rowsCache = rows;
        if (sel < first) first = sel;
        if (sel >= first + rows) first = sel - rows + 1;
        first = Math.max(0, Math.min(first, Math.max(0, n - rows)));
        boolean bar = n > rows;
        float right = bar ? w - 6 : w;
        for (int r = 0; r < rows && first + r < n; r++) {
            int i = first + r;
            Item it = items.get(i);
            float top = LcdView.TITLE_H + 1 + r * ROW;
            boolean on = i == sel;
            int col = on ? bg : ink;
            if (on) lcd.rect(c, 0, top, right, top + ROW, ink);
            float x = 4;
            if (it.app != null) {
                lcd.appIcon(c, it.app, x, top + 3, 14, col);
                x += 18;
            } else if (it.glyph != null) {
                lcd.fill.setColor(col);
                lcd.fill.setStyle(Paint.Style.FILL);
                Glyphs.draw(c, lcd.fill, it.glyph, x, top + 3, 14f / 12f);
                x += 18;
            }
            String v = it.value != null ? it.value.get() : null;
            float vw = 0;
            if (v != null && !v.isEmpty()) vw = lcd.text(c, v, right - 4, top + ROW - 5, 18, Paint.Align.RIGHT, col) + 8;
            lcd.text(c, lcd.fit(it.label, 20, right - x - 4 - vw), x, top + ROW - 4, 20, Paint.Align.LEFT, col);
        }
        if (bar) {
            float t = LcdView.TITLE_H + 2, b = LcdView.TITLE_H + rows * ROW;
            lcd.rect(c, w - 3, t, w - 2, b, ink);
            float th = Math.max(8, (b - t) * rows / n);
            float ty = t + (b - t - th) * first / Math.max(1, n - rows);
            lcd.rect(c, w - 5, ty, w, ty + th, ink);
        }
    }

    String emptyText() { return "(vacío)"; }

    @Override String softL() { return leftAction != null && !items.isEmpty() ? leftLabel : ""; }
    @Override String softC() { return items.isEmpty() ? "" : "Elegir"; }
    @Override String softR() { return "Atrás"; }

    void activate(int i) {
        if (i < 0 || i >= items.size()) return;
        sel = i;
        Runnable a = items.get(i).action;
        if (a != null) a.run();
    }

    @Override boolean onKey(int k, boolean repeat) {
        int n = items.size();
        switch (k) {
            case Keys.UP: if (n > 0) sel = sel <= 0 ? (repeat ? 0 : n - 1) : sel - 1; return true;
            case Keys.DOWN: if (n > 0) sel = sel >= n - 1 ? (repeat ? n - 1 : 0) : sel + 1; return true;
            case Keys.LEFT: sel = Math.max(0, sel - rowsCache); return true;
            case Keys.RIGHT: sel = Math.min(Math.max(0, n - 1), sel + rowsCache); return true;
            case Keys.OK: activate(sel); return true;
            case Keys.SOFT_L:
                if (leftAction != null && n > 0) leftAction.run(items.get(sel), sel);
                return true;
            case Keys.SOFT_R: lcd.pop(); return true;
            default:
                if (digitShortcuts && Keys.isDigit(k) && Keys.digit(k) >= 1 && Keys.digit(k) <= n) {
                    activate(Keys.digit(k) - 1);
                    return true;
                }
                return false;
        }
    }

    private int rowsCache = 5;

    @Override void onTap(float x, float y, float w, float h) {
        rowsCache = rows(h);
        if (y < LcdView.TITLE_H) return;
        int i = first + (int) ((y - LcdView.TITLE_H - 1) / ROW);
        if (i < items.size() && i - first < rowsCache) activate(i);
    }

    @Override void onLongTap(float x, float y, float w, float h) {
        if (leftAction == null || y < LcdView.TITLE_H) return;
        int i = first + (int) ((y - LcdView.TITLE_H - 1) / ROW);
        if (i < items.size()) { sel = i; leftAction.run(items.get(i), i); }
    }

    @Override void onDrag(float dy, float w, float h) {
        rowsCache = rows(h);
        dragAcc += dy;
        int n = items.size();
        while (dragAcc >= ROW) { dragAcc -= ROW; if (first + rowsCache < n) { first++; if (sel < first) sel = first; } }
        while (dragAcc <= -ROW) { dragAcc += ROW; if (first > 0) { first--; if (sel >= first + rowsCache) sel = first + rowsCache - 1; } }
    }
}
