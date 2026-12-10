package org.retrolcd.launcher;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.HashMap;

/** La "pantalla LCD": dibuja todo con Canvas, sin layouts ni WebView. */
final class LcdView extends View {
    static final float W = 240f, SOFT_H = 18f, TITLE_H = 20f, STATUS_H = 17f;

    final MainActivity act;
    final Prefs prefs;
    final AppRepo repo;
    Palette pal;
    final Typeface font;

    final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint gridPaint = new Paint();
    private final Paint iconPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final ArrayList<Screen> stack = new ArrayList<>();
    private final HashMap<String, Bitmap> iconCache = new HashMap<>();
    private final GestureDetector gestures;

    float scale = 1f, logicalH = 300f;
    int battery = -1;
    boolean charging;
    int signal = -1;
    /** AudioManager.RINGER_MODE_*: 0 silencio, 1 vibración, 2 normal. */
    int ringer = 2;
    private String notice;
    private long noticeUntil;

    LcdView(MainActivity a, Prefs p, AppRepo r) {
        super(a);
        act = a;
        prefs = p;
        repo = r;
        pal = Palette.get(p.theme());
        Typeface tf;
        try {
            tf = Typeface.createFromAsset(a.getAssets(), "fonts/VT323-Regular.ttf");
        } catch (RuntimeException e) {
            tf = Typeface.MONOSPACE;
        }
        font = tf;
        text.setTypeface(font);
        setFocusable(false);
        gestures = new GestureDetector(a, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }

            @Override public boolean onSingleTapUp(MotionEvent e) {
                float x = e.getX() / scale, y = e.getY() / scale;
                if (y >= logicalH - SOFT_H) {
                    int k = x < W / 3 ? Keys.SOFT_L : (x > W * 2 / 3 ? Keys.SOFT_R : Keys.OK);
                    act.feedback(k);
                    key(k, false);
                } else {
                    if (y < STATUS_H) return true;
                    act.feedback(Keys.OK);
                    top().onTap(x, y - STATUS_H, W, logicalH - STATUS_H);
                    invalidate();
                }
                return true;
            }

            @Override public void onLongPress(MotionEvent e) {
                act.feedback(Keys.OK);
                top().onLongTap(e.getX() / scale, e.getY() / scale - STATUS_H, W, logicalH - STATUS_H);
                invalidate();
            }

            @Override public boolean onScroll(MotionEvent e1, MotionEvent e2, float dx, float dy) {
                top().onDrag(dy / scale, W, logicalH - STATUS_H);
                invalidate();
                return true;
            }

            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (Math.abs(vx) > Math.abs(vy)) top().onSwipe(vx > 0 ? Keys.RIGHT : Keys.LEFT);
                else top().onSwipe(vy > 0 ? Keys.DOWN : Keys.UP);
                invalidate();
                return true;
            }
        });
        stack.add(new HomeScreen(this));
    }

    // ---------- pila de pantallas ----------

    Screen top() { return stack.get(stack.size() - 1); }

    void push(Screen s) {
        top().onHide();
        stack.add(s);
        s.onShow();
        invalidate();
    }

    void pop() {
        if (stack.size() > 1) {
            stack.remove(stack.size() - 1).onHide();
            top().onShow();
        }
        invalidate();
    }

    /** Cierra n pantallas de una vez (p. ej. tras elegir algo en un submenú). */
    void pop(int n) { for (int i = 0; i < n; i++) pop(); }

    void goHome() {
        while (stack.size() > 1) stack.remove(stack.size() - 1).onHide();
        top().onShow();
        invalidate();
    }

    boolean atHome() { return stack.size() == 1; }

    void key(int k, boolean repeat) {
        Screen s = top();
        if (!s.onKey(k, repeat)) {
            if (k == Keys.END) goHome();
            else if (k == Keys.BACK || k == Keys.CLEAR) pop();
        }
        invalidate();
    }

    void refresh() {
        for (Screen s : stack) s.onRefresh();
        invalidate();
    }

    void setPalette(int i) {
        prefs.theme(i);
        pal = Palette.get(i);
        iconCache.clear();
        gridPaint.setShader(null);
        backlight = null;
        invalidate();
    }

    void clearIconCache() { iconCache.clear(); invalidate(); }

    void notice(String msg) {
        notice = msg;
        noticeUntil = SystemClock.uptimeMillis() + 1600;
        invalidate();
        postInvalidateDelayed(1700);
    }

    // ---------- acciones ----------

    void launch(AppRepo.App a) {
        if (a == null) return;
        Intent i = Intent.makeMainActivity(a.cn)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        start(i);
    }

    boolean start(Intent i) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            act.startActivity(i);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            notice("No disponible");
            return false;
        }
    }

    /** Abre el marcador del sistema con el número; no necesita el permiso CALL_PHONE. */
    void dial(String number) {
        Intent i = new Intent(Intent.ACTION_DIAL);
        if (number != null && !number.isEmpty()) i.setData(Uri.parse("tel:" + Uri.encode(number)));
        start(i);
    }

    // ---------- dibujo ----------

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        scale = w / W;
        logicalH = h / scale;
        gridPaint.setShader(null);
        backlight = null;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        return gestures.onTouchEvent(e) || super.onTouchEvent(e);
    }

    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        // 1) Retroiluminación: el centro algo más claro que los bordes.
        if (backlight == null || backlightFor != pal) {
            backlightFor = pal;
            backlight = new android.graphics.RadialGradient(w * 0.5f, h * 0.42f, Math.max(w, h) * 0.78f,
                    new int[]{Skin.shade(pal.bg, 1.10f), pal.bg, Skin.shade(pal.bg, 0.80f)},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
        }
        layerPaint.setShader(backlight);
        c.drawRect(0, 0, w, h, layerPaint);
        if (prefs.grid()) drawGrid(c);

        c.save();
        c.scale(scale, scale);
        // 2) Sombra de los píxeles sobre el fondo del LCD (como en las pantallas reales).
        Palette real = pal;
        pal = Palette.shadowOf(real);
        c.save();
        c.translate(0.9f, 1.2f);
        drawContent(c);
        c.restore();
        pal = real;
        // 3) Contenido.
        drawContent(c);
        c.restore();

        // 4) Cristal: sombra interior en los bordes y reflejo diagonal.
        Skin.glass(c, w, h, getResources().getDisplayMetrics().density, layerPaint);
    }

    private android.graphics.RadialGradient backlight;
    private Palette backlightFor;
    private final Paint layerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private void drawContent(Canvas c) {
        Screen s = top();
        statusBar(c);
        c.save();
        c.translate(0, STATUS_H);
        s.draw(c, W, logicalH - STATUS_H);
        c.restore();
        softKeys(c, s.softL(), s.softC(), s.softR());
        if (notice != null) {
            if (SystemClock.uptimeMillis() < noticeUntil) drawNotice(c);
            else if (pal == Palette.get(prefs.theme())) notice = null;
        }
    }

    /** Retícula de puntos tipo matriz LCD, en píxeles reales (barata: un shader de 3x3). */
    private void drawGrid(Canvas c) {
        if (gridPaint.getShader() == null) {
            int cell = Math.max(3, Math.round(scale));
            Bitmap b = Bitmap.createBitmap(cell, cell, Bitmap.Config.ARGB_8888);
            int line = (pal.ink & 0x00FFFFFF) | 0x14000000;
            for (int i = 0; i < cell; i++) {
                b.setPixel(i, cell - 1, line);
                b.setPixel(cell - 1, i, line);
            }
            gridPaint.setShader(new BitmapShader(b, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
        }
        c.drawRect(0, 0, getWidth(), getHeight(), gridPaint);
    }

    float text(Canvas c, String s, float x, float baseline, float size, Paint.Align align, int color) {
        text.setTextSize(size);
        text.setTextAlign(align);
        text.setColor(color);
        c.drawText(s, x, baseline, text);
        return text.measureText(s);
    }

    float measure(String s, float size) {
        text.setTextSize(size);
        return text.measureText(s);
    }

    String fit(String s, float size, float maxW) {
        if (s == null) return "";
        text.setTextSize(size);
        if (text.measureText(s) <= maxW) return s;
        int n = text.breakText(s, true, maxW - text.measureText("…"), null);
        return s.substring(0, Math.max(0, n)) + "…";
    }

    void rect(Canvas c, float l, float t, float r, float b, int color) {
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(color);
        c.drawRect(l, t, r, b, fill);
    }

    void frame(Canvas c, float l, float t, float r, float b, float sw, int color) {
        rect(c, l, t, r, t + sw, color);
        rect(c, l, b - sw, r, b, color);
        rect(c, l, t, l + sw, b, color);
        rect(c, r - sw, t, r, b, color);
    }

    void title(Canvas c, String t) {
        rect(c, 0, 0, W, TITLE_H, pal.ink);
        text(c, fit(t, 20, W - 8), W / 2, TITLE_H - 5, 20, Paint.Align.CENTER, pal.bg);
    }

    void softKeys(Canvas c, String l, String m, String r) {
        float y = logicalH - 4;
        if (l != null && !l.isEmpty()) text(c, l, 4, y, 18, Paint.Align.LEFT, pal.ink);
        if (m != null && !m.isEmpty()) text(c, m, W / 2, y, 18, Paint.Align.CENTER, pal.ink);
        if (r != null && !r.isEmpty()) text(c, r, W - 4, y, 18, Paint.Align.RIGHT, pal.ink);
    }

    /**
     * Barra de estado propia dentro del LCD (la del sistema está oculta):
     * cobertura, perfil de sonido, hora (fuera de inicio) y batería. Ninguno requiere permisos.
     */
    private void statusBar(Canvas c) {
        int ink = pal.ink;
        float x = 5;
        if (signal >= 0) {
            for (int i = 0; i < 4; i++) {
                float bh = 3 + i * 2.5f;
                if (i < signal) rect(c, x + i * 4, 13 - bh, x + i * 4 + 3, 13, ink);
                else rect(c, x + i * 4, 12, x + i * 4 + 3, 13, ink);
            }
            x += 20;
        }
        // Perfil de sonido: altavoz, con ondas (normal), con rayas (vibrar) o con X (silencio).
        rect(c, x, 6, x + 3, 10, ink);
        fill.setStyle(Paint.Style.FILL);
        android.graphics.Path sp = new android.graphics.Path();
        sp.moveTo(x + 3, 6); sp.lineTo(x + 7, 3); sp.lineTo(x + 7, 13); sp.lineTo(x + 3, 10); sp.close();
        c.drawPath(sp, fill);
        if (ringer == 2) { rect(c, x + 9, 6, x + 10, 10, ink); rect(c, x + 12, 4, x + 13, 12, ink); }
        else if (ringer == 1) { rect(c, x + 9, 4, x + 10, 12, ink); rect(c, x + 12, 4, x + 13, 12, ink); }
        else { text(c, "x", x + 11, 12, 14, Paint.Align.CENTER, ink); }
        if (!atHome()) {
            String t = new java.text.SimpleDateFormat(act.is24h() ? "HH:mm" : "h:mm", java.util.Locale.getDefault())
                    .format(new java.util.Date());
            text(c, t, W / 2, 13, 17, Paint.Align.CENTER, ink);
        }
        if (battery >= 0) {
            float r = W - 5, l = r - 20;
            frame(c, l, 4, r, 13, 1.5f, ink);
            rect(c, l - 2, 6.5f, l, 10.5f, ink);
            float fw = 16f * battery / 100f;
            rect(c, r - 2 - fw, 6, r - 2, 11, ink);
            text(c, battery + "%" + (charging ? "+" : ""), l - 4, 13.5f, 16, Paint.Align.RIGHT, ink);
        }
    }

    private void drawNotice(Canvas c) {
        float w = Math.min(W - 20, measure(notice, 20) + 24), h = 30;
        float l = (W - w) / 2, t = (logicalH - h) / 2;
        rect(c, l, t, l + w, t + h, pal.bg);
        frame(c, l, t, l + w, t + h, 2, pal.ink);
        text(c, notice, W / 2, t + 21, 20, Paint.Align.CENTER, pal.ink);
    }

    /** Icono de app: pixel-art propio, o el icono real teñido al color del LCD. */
    void appIcon(Canvas c, AppRepo.App a, float x, float y, float size, int color) {
        if (a == null) return;
        if (prefs.realIcons()) {
            Bitmap b = tinted(a, color);
            if (b != null) {
                iconPaint.setColorFilter(null);
                c.drawBitmap(b, null, new android.graphics.RectF(x, y, x + size, y + size), iconPaint);
                return;
            }
        }
        String[] g = Glyphs.forApp(a.cn.getPackageName(), a.norm);
        fill.setColor(color);
        fill.setStyle(Paint.Style.FILL);
        if (g != null) {
            Glyphs.draw(c, fill, g, x, y, size / 12f);
        } else {
            float sw = Math.max(1, size / 12f);
            frame(c, x + sw, y + sw, x + size - sw, y + size - sw, sw, color);
            String letter = a.label.isEmpty() ? "?" : a.label.substring(0, 1).toUpperCase();
            text(c, letter, x + size / 2, y + size * 0.8f, size * 0.9f, Paint.Align.CENTER, color);
        }
    }

    private Bitmap tinted(AppRepo.App a, int color) {
        String key = a.cn.flattenToShortString() + "#" + Integer.toHexString(color);
        Bitmap b = iconCache.get(key);
        if (b != null || iconCache.containsKey(key)) return b;
        try {
            Drawable d = act.getPackageManager().getActivityIcon(a.cn);
            int px = 48;
            Bitmap raw = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
            Canvas cc = new Canvas(raw);
            d.setBounds(0, 0, px, px);
            d.draw(cc);
            b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
            Paint p = new Paint();
            // Lo oscuro del icono se vuelve "tinta"; lo claro, transparente.
            float r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, bl = color & 0xFF;
            p.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(new float[]{
                    0, 0, 0, 0, r,
                    0, 0, 0, 0, g,
                    0, 0, 0, 0, bl,
                    -0.30f, -0.59f, -0.11f, 1, 0})));
            new Canvas(b).drawBitmap(raw, 0, 0, p);
            raw.recycle();
        } catch (Exception e) {
            b = null;
        }
        iconCache.put(key, b);
        return b;
    }
}
