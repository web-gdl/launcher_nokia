package org.retrolcd.launcher;

import android.graphics.Canvas;
import android.graphics.Paint;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Random;

/** Juego de la serpiente, escrito desde cero. Teclas 2/4/6/8, cruceta o deslizar. */
final class SnakeScreen extends Screen implements Runnable {
    private static final float CELL = 6f, HEADER = 18f;
    private final Random rnd = new Random();
    private final ArrayDeque<int[]> body = new ArrayDeque<>();
    private int cols, rows, dx = 1, dy = 0, ndx = 1, ndy = 0, score, foodX, foodY;
    private boolean running, paused, over;
    private float ox, oy;

    SnakeScreen(LcdView lcd) { super(lcd); }

    private void reset() {
        body.clear();
        int cx = cols / 2, cy = rows / 2;
        for (int i = 0; i < 4; i++) body.addLast(new int[]{cx - i, cy});
        dx = ndx = 1;
        dy = ndy = 0;
        score = 0;
        over = false;
        paused = false;
        placeFood();
    }

    private void placeFood() {
        for (int tries = 0; tries < 500; tries++) {
            int x = rnd.nextInt(cols), y = rnd.nextInt(rows);
            if (!occupied(x, y)) { foodX = x; foodY = y; return; }
        }
    }

    private boolean occupied(int x, int y) {
        for (int[] p : body) if (p[0] == x && p[1] == y) return true;
        return false;
    }

    private long delay() { return Math.max(70, 150 - score * 2L); }

    @Override void onShow() {
        running = true;
        lcd.removeCallbacks(this);
        lcd.postDelayed(this, delay());
    }

    @Override void onHide() {
        running = false;
        lcd.removeCallbacks(this);
    }

    @Override public void run() {
        if (!running) return;
        if (cols > 0 && !paused && !over) step();
        lcd.invalidate();
        lcd.postDelayed(this, delay());
    }

    private void step() {
        dx = ndx;
        dy = ndy;
        int[] head = body.peekFirst();
        int nx = head[0] + dx, ny = head[1] + dy;
        boolean eat = nx == foodX && ny == foodY;
        if (!eat) body.pollLast();
        if (nx < 0 || ny < 0 || nx >= cols || ny >= rows || occupied(nx, ny)) {
            over = true;
            if (score > lcd.prefs.snakeBest()) lcd.prefs.snakeBest(score);
            return;
        }
        body.addFirst(new int[]{nx, ny});
        if (eat) { score++; placeFood(); }
    }

    @Override void draw(Canvas c, float w, float h) {
        int ink = lcd.pal.ink;
        int nc = (int) ((w - 6) / CELL), nr = (int) ((h - HEADER - LcdView.SOFT_H - 6) / CELL);
        if (nc != cols || nr != rows) { cols = nc; rows = nr; reset(); }
        ox = (w - cols * CELL) / 2;
        oy = HEADER + 2;
        lcd.text(c, "Puntos " + score, 4, 15, 18, Paint.Align.LEFT, ink);
        lcd.text(c, "Récord " + Math.max(score, lcd.prefs.snakeBest()), w - 4, 15, 18, Paint.Align.RIGHT, ink);
        lcd.frame(c, ox - 2, oy - 2, ox + cols * CELL + 2, oy + rows * CELL + 2, 1.5f, ink);
        for (Iterator<int[]> it = body.iterator(); it.hasNext(); ) {
            int[] p = it.next();
            lcd.rect(c, ox + p[0] * CELL + 0.5f, oy + p[1] * CELL + 0.5f, ox + (p[0] + 1) * CELL - 0.5f, oy + (p[1] + 1) * CELL - 0.5f, ink);
        }
        float fx = ox + foodX * CELL, fy = oy + foodY * CELL;
        lcd.rect(c, fx + 2, fy, fx + 4, fy + CELL, ink);
        lcd.rect(c, fx, fy + 2, fx + CELL, fy + 4, ink);
        if (over || paused) {
            String msg = over ? "Fin del juego" : "Pausa";
            float bw = lcd.measure(msg, 24) + 20, cy = oy + rows * CELL / 2;
            lcd.rect(c, (w - bw) / 2, cy - 18, (w + bw) / 2, cy + 10, lcd.pal.bg);
            lcd.frame(c, (w - bw) / 2, cy - 18, (w + bw) / 2, cy + 10, 2, ink);
            lcd.text(c, msg, w / 2, cy + 3, 24, Paint.Align.CENTER, ink);
        }
    }

    @Override String softL() { return over ? "" : (paused ? "Seguir" : "Pausa"); }
    @Override String softC() { return over ? "Otra vez" : ""; }
    @Override String softR() { return "Salir"; }

    private void turn(int k) {
        if (paused || over) return;
        // Se compara con la dirección real (dx/dy) para no poder girar 180° en un mismo paso.
        if (k == Keys.UP && dy == 0) { ndx = 0; ndy = -1; }
        else if (k == Keys.DOWN && dy == 0) { ndx = 0; ndy = 1; }
        else if (k == Keys.LEFT && dx == 0) { ndx = -1; ndy = 0; }
        else if (k == Keys.RIGHT && dx == 0) { ndx = 1; ndy = 0; }
    }

    @Override boolean onKey(int k, boolean repeat) {
        if (Keys.isDigit(k)) {
            int d = Keys.digit(k);
            if (d == 2) k = Keys.UP; else if (d == 8) k = Keys.DOWN; else if (d == 4) k = Keys.LEFT;
            else if (d == 6) k = Keys.RIGHT; else if (d == 5) k = Keys.OK; else return true;
        }
        if (Keys.isDirection(k)) { turn(k); return true; }
        switch (k) {
            case Keys.OK:
            case Keys.SOFT_L:
                if (over) reset(); else paused = !paused;
                return true;
            case Keys.SOFT_R: lcd.pop(); return true;
            default: return false;
        }
    }

    @Override void onSwipe(int dirKey) { turn(dirKey); }

    @Override void onTap(float x, float y, float w, float h) {
        if (over) reset();
    }
}
