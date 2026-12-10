package org.retrolcd.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** Teclado de teléfono clásico dibujado con Canvas: teclas de función, cruceta, llamar/colgar y 0-9 * #. */
final class KeypadView extends View {
    interface Listener { void onKeypad(int key, boolean repeat); }

    private static final String[] SUB = {"", "", "abc", "def", "ghi", "jkl", "mno", "pqrs", "tuv", "wxyz"};
    private static final int BG = 0xFF101214, KEY = 0xFF26292E, KEY_ON = 0xFF3D434A, TXT = 0xFFECEFF1, SUBTXT = 0xFF8E959C;

    private final Listener listener;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF softL = new RectF(), softR = new RectF(), call = new RectF(), end = new RectF();
    private final RectF[] grid = new RectF[12];
    private float cx, cy, rOuter, rInner, radius;
    private int pressed = Keys.NONE;
    private final Runnable repeater = new Runnable() {
        @Override public void run() {
            if (pressed != Keys.NONE) {
                listener.onKeypad(pressed, true);
                postDelayed(this, 80);
            }
        }
    };

    KeypadView(Context c, Listener l) {
        super(c);
        listener = l;
        for (int i = 0; i < 12; i++) grid[i] = new RectF();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        float pad = Math.min(w, h) * 0.03f;
        float row = h / 6f, colW = w / 3f;
        radius = row * 0.30f;
        softL.set(pad, pad, colW - pad, row - pad / 2);
        call.set(pad, row + pad / 2, colW - pad, 2 * row - pad);
        softR.set(2 * colW + pad, pad, w - pad, row - pad / 2);
        end.set(2 * colW + pad, row + pad / 2, w - pad, 2 * row - pad);
        cx = w / 2f;
        cy = row;
        rOuter = Math.min(colW / 2f, row) - pad;
        rInner = rOuter * 0.4f;
        for (int i = 0; i < 12; i++) {
            int r = i / 3, col = i % 3;
            grid[i].set(col * colW + pad, (2 + r) * row + pad, (col + 1) * colW - pad, (3 + r) * row - pad);
        }
    }

    /** Orden de la rejilla: 1 2 3 / 4 5 6 / 7 8 9 / * 0 # */
    private static int gridKey(int i) {
        if (i < 9) return Keys.DIGIT0 + i + 1;
        if (i == 9) return Keys.STAR;
        if (i == 10) return Keys.DIGIT0;
        return Keys.HASH;
    }

    private int hit(float x, float y) {
        if (softL.contains(x, y)) return Keys.SOFT_L;
        if (softR.contains(x, y)) return Keys.SOFT_R;
        if (call.contains(x, y)) return Keys.CALL;
        if (end.contains(x, y)) return Keys.END;
        float dx = x - cx, dy = y - cy;
        double d = Math.hypot(dx, dy);
        if (d <= rInner) return Keys.OK;
        if (d <= rOuter * 1.1f) {
            if (Math.abs(dx) > Math.abs(dy)) return dx > 0 ? Keys.RIGHT : Keys.LEFT;
            return dy > 0 ? Keys.DOWN : Keys.UP;
        }
        for (int i = 0; i < 12; i++) if (grid[i].contains(x, y)) return gridKey(i);
        return Keys.NONE;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                int k = hit(e.getX(), e.getY());
                pressed = k;
                invalidate();
                if (k != Keys.NONE) {
                    listener.onKeypad(k, false);
                    if (Keys.isDirection(k) || k == Keys.SOFT_R) postDelayed(repeater, 450);
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(repeater);
                pressed = Keys.NONE;
                invalidate();
                return true;
            default:
                return true;
        }
    }

    private void key(Canvas c, RectF r, int k) {
        Skin.key(c, r, radius, pressed == k, p);
    }

    private float dy(int k, RectF r) { return pressed == k ? r.height() * 0.02f : 0; }

    /** Auricular (llamar/colgar): arco grueso con puntas redondeadas. */
    private void handset(Canvas c, RectF r, int k, int color, boolean down) {
        float w = r.width() * 0.30f, hh = r.height() * 0.42f, y = r.centerY() + dy(k, r) + (down ? -hh * 0.1f : hh * 0.25f);
        RectF o = new RectF(r.centerX() - w / 2, y - hh / 2, r.centerX() + w / 2, y + hh / 2);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(r.height() * 0.11f);
        p.setColor(0x66000000);
        c.save();
        c.translate(0, r.height() * 0.03f);
        c.drawArc(o, down ? 20 : 200, 140, false, p);
        c.restore();
        p.setColor(color);
        c.drawArc(o, down ? 20 : 200, 140, false, p);
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStyle(Paint.Style.FILL);
    }

    private void softBar(Canvas c, RectF r, int k) {
        float w = r.width() * 0.26f, t = Math.max(3, r.height() * 0.07f), y = r.centerY() + dy(k, r);
        p.setColor(0x66000000);
        c.drawRoundRect(r.centerX() - w / 2, y - t / 2 + 2, r.centerX() + w / 2, y + t / 2 + 2, t, t, p);
        p.setColor(0xFFE8EAED);
        c.drawRoundRect(r.centerX() - w / 2, y - t / 2, r.centerX() + w / 2, y + t / 2, t, t, p);
    }

    @Override protected void onDraw(Canvas c) {
        key(c, softL, Keys.SOFT_L);
        softBar(c, softL, Keys.SOFT_L);
        key(c, softR, Keys.SOFT_R);
        softBar(c, softR, Keys.SOFT_R);
        key(c, call, Keys.CALL);
        handset(c, call, Keys.CALL, 0xFF34D07A, false);
        key(c, end, Keys.END);
        handset(c, end, Keys.END, 0xFFFF4D4D, true);

        // Cruceta: una tecla basculante cuadrada con aro metálico y botón central.
        RectF pad = new RectF(cx - rOuter, cy - rOuter * 0.92f, cx + rOuter, cy + rOuter * 0.92f);
        boolean dirDown = Keys.isDirection(pressed);
        Skin.key(c, pad, rOuter * 0.42f, dirDown, p);
        p.setColor(0xFF9AA0A6);
        float a = rOuter * 0.10f, m = rOuter * 0.74f, off = dirDown ? pad.height() * 0.02f : 0;
        tri(c, cx, cy - m * 0.92f + off, 0, -a);
        tri(c, cx, cy + m * 0.92f + off, 0, a);
        tri(c, cx - m, cy + off, -a, 0);
        tri(c, cx + m, cy + off, a, 0);
        float ir = rInner * 1.15f;
        RectF ok = new RectF(cx - ir, cy - ir * 0.9f, cx + ir, cy + ir * 0.9f);
        Skin.key(c, ok, ir * 0.38f, pressed == Keys.OK, p);
        float okOff = pressed == Keys.OK ? ok.height() * 0.02f : 0;
        RectF ring = new RectF(ok.left + ir * 0.12f, ok.top + ir * 0.12f + okOff, ok.right - ir * 0.12f, ok.bottom - ir * 0.12f + okOff);
        Skin.metalRing(c, ring, ir * 0.3f, Math.max(3f, ir * 0.16f), p);

        for (int i = 0; i < 12; i++) {
            RectF r = grid[i];
            int k = gridKey(i);
            key(c, r, k);
            String main = k == Keys.STAR ? "*" : (k == Keys.HASH ? "#" : String.valueOf(Keys.digit(k)));
            String sub = Keys.isDigit(k) ? SUB[Keys.digit(k)] : (k == Keys.STAR ? "+" : "");
            if (k == Keys.DIGIT0) sub = "_";
            p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            p.setTextSize(r.height() * 0.46f);
            float mw = p.measureText(main);
            p.setTypeface(android.graphics.Typeface.DEFAULT);
            p.setTextSize(r.height() * 0.22f);
            float sw = p.measureText(sub);
            float x = r.centerX() - (mw + sw + 5) / 2f;
            float base = r.centerY() + r.height() * 0.15f + dy(k, r);
            p.setTextAlign(Paint.Align.LEFT);
            p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            p.setTextSize(r.height() * 0.46f);
            p.setColor(0x99000000);
            c.drawText(main, x, base + 2, p);
            p.setColor(TXT);
            c.drawText(main, x, base, p);
            p.setTypeface(android.graphics.Typeface.DEFAULT);
            p.setTextSize(r.height() * 0.22f);
            p.setColor(SUBTXT);
            c.drawText(sub, x + mw + 5, base, p);
        }
    }

    private final android.graphics.Path tri = new android.graphics.Path();

    private void tri(Canvas c, float x, float y, float dx, float dy) {
        tri.reset();
        // Punta en (x+dx, y+dy), base perpendicular.
        tri.moveTo(x + dx, y + dy);
        tri.lineTo(x - dx - dy, y - dy + dx);
        tri.lineTo(x - dx + dy, y - dy - dx);
        tri.close();
        c.drawPath(tri, p);
    }
}
