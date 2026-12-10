package org.retrolcd.launcher;

/** Colores de pantalla LCD. Todos originales. */
final class Palette {
    final String name;
    final int bg, ink;

    private Palette(String name, int bg, int ink) { this.name = name; this.bg = bg; this.ink = ink; }

    static final Palette[] ALL = {
            new Palette("Verde clásico", 0xFFB3BE45, 0xFF1E2410),
            new Palette("Ámbar", 0xFFE3A83E, 0xFF2A1700),
            new Palette("Azul hielo", 0xFF8EC3E0, 0xFF0B1E33),
            new Palette("Papel gris", 0xFFC9CBC0, 0xFF1A1A1A),
            new Palette("Nocturno", 0xFF0C140C, 0xFF7CF06B),
    };

    static Palette get(int i) { return ALL[(i < 0 || i >= ALL.length) ? 0 : i]; }
}
