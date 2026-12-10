package org.retrolcd.launcher;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** Acabados "realistas" dibujados en código: carcasa, marco, cristal y teclas 3D. Sin imágenes. */
final class Skin {
    private Skin() {}

    static int shade(int color, float f) {
        int a = color >>> 24;
        int r = Math.min(255, Math.round(((color >> 16) & 0xFF) * f));
        int g = Math.min(255, Math.round(((color >> 8) & 0xFF) * f));
        int b = Math.min(255, Math.round((color & 0xFF) * f));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Cristal sobre el LCD: sombra interior en los bordes + reflejo diagonal suave. */
    static void glass(Canvas c, int w, int h, float dp, Paint p) {
        float in = 9 * dp;
        p.setShader(new LinearGradient(0, 0, 0, in, 0x66000000, 0x00000000, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, in, p);
        p.setShader(new LinearGradient(0, 0, in * 0.7f, 0, 0x44000000, 0x00000000, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, in * 0.7f, h, p);
        p.setShader(new LinearGradient(w, 0, w - in * 0.7f, 0, 0x33000000, 0x00000000, Shader.TileMode.CLAMP));
        c.drawRect(w - in * 0.7f, 0, w, h, p);
        p.setShader(new LinearGradient(0, h, 0, h - in * 0.5f, 0x2A000000, 0x00000000, Shader.TileMode.CLAMP));
        c.drawRect(0, h - in * 0.5f, w, h, p);
        // Reflejo general.
        p.setShader(new LinearGradient(0, 0, w * 0.75f, h * 0.65f,
                new int[]{0x30FFFFFF, 0x0CFFFFFF, 0x00FFFFFF}, new float[]{0f, 0.42f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        // Banda de brillo diagonal.
        Path band = new Path();
        band.moveTo(w * 0.52f, 0);
        band.lineTo(w * 0.74f, 0);
        band.lineTo(0, h * 0.62f);
        band.lineTo(0, h * 0.36f);
        band.close();
        p.setShader(new LinearGradient(w * 0.6f, 0, 0, h * 0.5f, 0x16FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawPath(band, p);
        p.setShader(null);
    }

    /** Tecla 3D: sombra proyectada, cuerpo con degradado, filo de luz arriba y canto oscuro abajo. */
    static void key(Canvas c, RectF r, float rad, boolean pressed, Paint p) {
        float h = r.height();
        float lift = pressed ? h * 0.02f : h * 0.07f;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        // Sombra suave (varias capas).
        for (int i = 3; i >= 1; i--) {
            p.setColor((pressed ? 0x18000000 : 0x26000000));
            float g = i * h * 0.03f;
            c.drawRoundRect(r.left - g * 0.6f, r.top + lift * 0.6f, r.right + g * 0.6f, r.bottom + lift + g, rad + g, rad + g, p);
        }
        float top = r.top + (pressed ? lift : 0), bottom = r.bottom + (pressed ? lift : 0);
        // Canto (lateral) de la tecla.
        p.setColor(0xFF0B0C0E);
        c.drawRoundRect(r.left, top + lift * 0.5f, r.right, bottom + (pressed ? 0 : lift * 0.6f), rad, rad, p);
        // Cara superior.
        p.setShader(new LinearGradient(0, top, 0, bottom,
                pressed ? new int[]{0xFF26292E, 0xFF1C1E22} : new int[]{0xFF40444B, 0xFF2A2D32, 0xFF1F2125},
                pressed ? null : new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(r.left, top, r.right, bottom, rad, rad, p);
        // Brillo especular en la mitad superior.
        p.setShader(new LinearGradient(0, top, 0, top + h * 0.5f, pressed ? 0x10FFFFFF : 0x22FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawRoundRect(r.left + 2, top + 1.5f, r.right - 2, top + h * 0.5f, rad * 0.8f, rad * 0.8f, p);
        p.setShader(null);
        // Filo de luz.
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, h * 0.018f));
        p.setColor(pressed ? 0x14FFFFFF : 0x30FFFFFF);
        c.drawRoundRect(r.left + 0.5f, top + 0.5f, r.right - 0.5f, bottom - 0.5f, rad, rad, p);
        p.setStyle(Paint.Style.FILL);
    }

    /** Aro metálico cepillado (para la tecla central). */
    static void metalRing(Canvas c, RectF r, float rad, float width, Paint p) {
        p.setColor(0xFFFFFFFF); // el shader usa el alfa del Paint
        p.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                new int[]{0xFFF4F6F7, 0xFF9DA3A9, 0xFFE3E6E9, 0xFF6F757B, 0xFFC9CED2},
                new float[]{0f, 0.3f, 0.5f, 0.75f, 1f}, Shader.TileMode.CLAMP));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        c.drawRoundRect(r, rad, rad, p);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
    }

    /** Carcasa del teléfono: plástico/metal oscuro con luz cenital y viñeta. */
    static Drawable body() {
        return new Drawable() {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            private Shader base, vignette;

            @Override protected void onBoundsChange(Rect b) {
                base = new LinearGradient(0, b.top, 0, b.bottom,
                        new int[]{0xFF2B2E33, 0xFF1A1C20, 0xFF121416, 0xFF0C0D0F}, new float[]{0f, 0.35f, 0.75f, 1f},
                        Shader.TileMode.CLAMP);
                vignette = new RadialGradient(b.exactCenterX(), b.height() * 0.4f, Math.max(b.width(), b.height()) * 0.8f,
                        new int[]{0x00000000, 0x00000000, 0x66000000}, new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP);
            }

            @Override public void draw(Canvas c) {
                Rect b = getBounds();
                p.setShader(base);
                c.drawRect(b, p);
                p.setShader(vignette);
                c.drawRect(b, p);
                // Reflejo lateral del borde de la carcasa.
                p.setShader(new LinearGradient(b.left, 0, b.left + b.width() * 0.06f, 0, 0x18FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                c.drawRect(b.left, b.top, b.left + b.width() * 0.06f, b.bottom, p);
                p.setShader(new LinearGradient(b.right, 0, b.right - b.width() * 0.06f, 0, 0x10FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                c.drawRect(b.right - b.width() * 0.06f, b.top, b.right, b.bottom, p);
                p.setShader(null);
            }

            @Override public void setAlpha(int a) {}
            @Override public void setColorFilter(ColorFilter cf) {}
            @Override public int getOpacity() { return PixelFormat.OPAQUE; }
        };
    }

    /** Marco negro brillante alrededor del LCD, con canto iluminado. */
    static Drawable bezel(final float radius, final float dp) {
        return new Drawable() {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF r = new RectF();

            @Override public void draw(Canvas c) {
                Rect b = getBounds();
                r.set(b);
                // Sombra del marco sobre la carcasa.
                p.setStyle(Paint.Style.FILL);
                for (int i = 3; i >= 1; i--) {
                    p.setColor(0x22000000);
                    float g = i * 1.5f * dp;
                    c.drawRoundRect(r.left - g * 0.5f, r.top, r.right + g * 0.5f, r.bottom + g * 1.5f, radius + g, radius + g, p);
                }
                p.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                        new int[]{0xFF3A3E44, 0xFF0E0F11, 0xFF050607}, new float[]{0f, 0.12f, 1f}, Shader.TileMode.CLAMP));
                c.drawRoundRect(r, radius, radius, p);
                p.setShader(null);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp);
                p.setColor(0x40FFFFFF);
                c.drawRoundRect(r.left + dp / 2, r.top + dp / 2, r.right - dp / 2, r.bottom - dp / 2, radius, radius, p);
                p.setStyle(Paint.Style.FILL);
            }

            @Override public void setAlpha(int a) {}
            @Override public void setColorFilter(ColorFilter cf) {}
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };
    }
}
