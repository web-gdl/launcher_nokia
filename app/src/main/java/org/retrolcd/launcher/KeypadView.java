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
        float pad = Math.min(w, h) * 0.02f;
        float row = h / 6f, colW = w / 3f;
        radius = row * 0.22f;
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
        p.setStyle(Paint.Style.FILL);
        p.setColor(pressed == k ? KEY_ON : KEY);
        c.drawRoundRect(r, radius, radius, p);
    }

    private void bar(Canvas c, RectF r, int color) {
        p.setColor(color);
        float w = r.width() * 0.28f, t = Math.max(3, r.height() * 0.07f);
        c.drawRoundRect(r.centerX() - w / 2, r.centerY() - t / 2, r.centerX() + w / 2, r.centerY() + t / 2, t, t, p);
    }

    @Override protected void onDraw(Canvas c) {
        c.drawColor(BG);
        key(c, softL, Keys.SOFT_L);
        bar(c, softL, TXT);
        key(c, softR, Keys.SOFT_R);
        bar(c, softR, TXT);
        key(c, call, Keys.CALL);
        bar(c, call, 0xFF3DDC84);
        key(c, end, Keys.END);
        bar(c, end, 0xFFFF5252);

        // Cruceta.
        p.setStyle(Paint.Style.FILL);
        p.setColor(Keys.isDirection(pressed) ? KEY_ON : KEY);
        c.drawCircle(cx, cy, rOuter, p);
        p.setColor(SUBTXT);
        float a = rOuter * 0.12f, m = (rOuter + rInner) / 2f;
        tri(c, cx, cy - m, 0, -a);
        tri(c, cx, cy + m, 0, a);
        tri(c, cx - m, cy, -a, 0);
        tri(c, cx + m, cy, a, 0);
        p.setColor(pressed == Keys.OK ? KEY_ON : 0xFF1A1C20);
        c.drawCircle(cx, cy, rInner, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(2, rInner * 0.12f));
        p.setColor(0xFFA7ADB3);
        c.drawCircle(cx, cy, rInner, p);
        p.setStyle(Paint.Style.FILL);

        for (int i = 0; i < 12; i++) {
            RectF r = grid[i];
            int k = gridKey(i);
            key(c, r, k);
            String main = k == Keys.STAR ? "*" : (k == Keys.HASH ? "#" : String.valueOf(Keys.digit(k)));
            String sub = Keys.isDigit(k) ? SUB[Keys.digit(k)] : (k == Keys.STAR ? "+" : "");
            if (k == Keys.DIGIT0) sub = "_";
            p.setTextSize(r.height() * 0.5f);
            p.setColor(TXT);
            float mw = p.measureText(main);
            p.setTextSize(r.height() * 0.24f);
            float sw = p.measureText(sub);
            float x = r.centerX() - (mw + sw + 6) / 2f;
            float base = r.centerY() + r.height() * 0.17f;
            p.setTextSize(r.height() * 0.5f);
            p.setTextAlign(Paint.Align.LEFT);
            c.drawText(main, x, base, p);
            p.setTextSize(r.height() * 0.24f);
            p.setColor(SUBTXT);
            c.drawText(sub, x + mw + 6, base, p);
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
