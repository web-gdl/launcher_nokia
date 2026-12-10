package org.retrolcd.launcher;

import android.content.Context;
import android.content.SharedPreferences;

/** Ajustes locales. Nada sale del teléfono: solo SharedPreferences privadas. */
final class Prefs {
    static final int SLOTS = 5;
    private final SharedPreferences sp;

    Prefs(Context c) { sp = c.getSharedPreferences("lcd", Context.MODE_PRIVATE); }

    int theme() { return sp.getInt("theme", 0); }
    void theme(int v) { sp.edit().putInt("theme", v).apply(); }

    boolean keypad() { return sp.getBoolean("keypad", true); }
    void keypad(boolean v) { sp.edit().putBoolean("keypad", v).apply(); }

    boolean tones() { return sp.getBoolean("tones", false); }
    void tones(boolean v) { sp.edit().putBoolean("tones", v).apply(); }

    boolean haptic() { return sp.getBoolean("haptic", true); }
    void haptic(boolean v) { sp.edit().putBoolean("haptic", v).apply(); }

    boolean realIcons() { return sp.getBoolean("realIcons", false); }
    void realIcons(boolean v) { sp.edit().putBoolean("realIcons", v).apply(); }

    boolean grid() { return sp.getBoolean("grid", true); }
    void grid(boolean v) { sp.edit().putBoolean("grid", v).apply(); }

    /** 0 = según el sistema, 1 = 24 h, 2 = 12 h */
    int clockMode() { return sp.getInt("clock", 0); }
    void clockMode(int v) { sp.edit().putInt("clock", v).apply(); }

    String carrier() { return sp.getString("carrier", ""); }
    void carrier(String v) { sp.edit().putString("carrier", v == null ? "" : v.trim()).apply(); }

    /** Componente aplanado ("paquete/clase") o null si el hueco está vacío. "" = vacío a propósito. */
    String slot(int i) { return sp.getString("slot" + i, null); }
    void slot(int i, String v) { sp.edit().putString("slot" + i, v).apply(); }

    int snakeBest() { return sp.getInt("snakeBest", 0); }
    void snakeBest(int v) { sp.edit().putInt("snakeBest", v).apply(); }
}
