package org.retrolcd.launcher;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Iconos pixel-art de 12x12 dibujados a mano para este proyecto. */
final class Glyphs {
    private Glyphs() {}

    static final String[] PHONE = {
            "............",
            ".###........",
            ".####.......",
            ".####.......",
            "..###.......",
            "...##.......",
            "...###......",
            "....###.....",
            ".....###.##.",
            "......######",
            ".......#####",
            "........###."};
    static final String[] SMS = {
            "............",
            ".##########.",
            ".#........#.",
            ".#.######.#.",
            ".#........#.",
            ".#.####...#.",
            ".#........#.",
            ".##########.",
            "...##.......",
            "...#........",
            "............",
            "............"};
    static final String[] CAMERA = {
            "............",
            "....####....",
            ".##########.",
            ".#........#.",
            ".#..####..#.",
            ".#.#....#.#.",
            ".#.#....#.#.",
            ".#..####..#.",
            ".#........#.",
            ".##########.",
            "............",
            "............"};
    static final String[] MAP = {
            "....####....",
            "...#....#...",
            "..#..##..#..",
            "..#.#..#.#..",
            "..#..##..#..",
            "...#....#...",
            "...#....#...",
            "....#..#....",
            "....#..#....",
            ".....##.....",
            "............",
            "............"};
    static final String[] MUSIC = {
            "......######",
            "......######",
            "......#....#",
            "......#....#",
            "......#....#",
            "......#....#",
            "......#....#",
            "...####.####",
            "..#####.####",
            "..####..###.",
            "............",
            "............"};
    static final String[] GLOBE = {
            "....####....",
            "..##.##.##..",
            ".#..#..#..#.",
            ".#..#..#..#.",
            "############",
            ".#..#..#..#.",
            ".#..#..#..#.",
            "############",
            ".#..#..#..#.",
            "..##.##.##..",
            "....####....",
            "............"};
    static final String[] GEAR = {
            ".....##.....",
            ".##.####.##.",
            ".##########.",
            "..###..###..",
            ".###....###.",
            "####....####",
            "####....####",
            ".###....###.",
            "..###..###..",
            ".##########.",
            ".##.####.##.",
            ".....##....."};
    static final String[] CLOCK = {
            "....####....",
            "..##....##..",
            ".#....#...#.",
            ".#....#...#.",
            "#.....#....#",
            "#.....####.#",
            "#..........#",
            ".#........#.",
            ".#........#.",
            "..##....##..",
            "....####....",
            "............"};
    static final String[] CALC = {
            ".##########.",
            ".#........#.",
            ".#..#####.#.",
            ".#........#.",
            ".##########.",
            ".#........#.",
            ".#.#.#.#..#.",
            ".#........#.",
            ".#.#.#.#..#.",
            ".#........#.",
            ".#.#.#.#..#.",
            ".##########."};
    static final String[] CONTACT = {
            "....####....",
            "...######...",
            "...######...",
            "...######...",
            "....####....",
            "............",
            "..########..",
            ".##########.",
            ".##########.",
            ".##########.",
            "............",
            "............"};
    static final String[] MAIL = {
            "............",
            "############",
            "##........##",
            "#.#......#.#",
            "#..#....#..#",
            "#...#..#...#",
            "#....##....#",
            "#..........#",
            "############",
            "............",
            "............",
            "............"};
    static final String[] GALLERY = {
            "############",
            "#..........#",
            "#.##.......#",
            "#.##.......#",
            "#......#...#",
            "#.....###..#",
            "#..#.#####.#",
            "#.##########",
            "############",
            "............",
            "............",
            "............"};
    static final String[] CALENDAR = {
            "..#.....#...",
            "############",
            "#..........#",
            "############",
            "#.#.#.#.#..#",
            "#..........#",
            "#.#.#.#.#..#",
            "#..........#",
            "#.#.#.#....#",
            "############",
            "............",
            "............"};
    static final String[] SNAKE = {
            "............",
            "........###.",
            "........#.#.",
            "........###.",
            ".........#..",
            "..######.#..",
            "..#....#.#..",
            "..#....###..",
            "..#.........",
            ".###........",
            "............",
            "............"};
    static final String[] APPS = {
            "............",
            ".###.###.###",
            ".###.###.###",
            "............",
            ".###.###.###",
            ".###.###.###",
            "............",
            ".###.###.###",
            ".###.###.###",
            "............",
            "............",
            "............"};

    /** Elige un icono por nombre de paquete y etiqueta; null = usar la inicial. */
    static String[] forApp(String pkg, String normLabel) {
        String s = (pkg == null ? "" : pkg.toLowerCase()) + " " + (normLabel == null ? "" : normLabel);
        if (has(s, "contact")) return CONTACT;
        if (has(s, "dialer", "phone", "telefono")) return PHONE;
        if (has(s, "messag", "mensaj", "sms", "mms", "whatsapp", "telegram", "signal", "thoughtcrime")) return SMS;
        if (has(s, "camera", "camara")) return CAMERA;
        if (has(s, "maps", "mapa", "waze", "osmand", "organicmaps")) return MAP;
        if (has(s, "music", "musica", "spotify", "player", "radio")) return MUSIC;
        if (has(s, "chrome", "browser", "firefox", "navegador", "opera", "brave", "duckduckgo", "fennec")) return GLOBE;
        if (has(s, "settings", "ajustes", "configuracion")) return GEAR;
        if (has(s, "clock", "reloj", "alarm")) return CLOCK;
        if (has(s, "calc")) return CALC;
        if (has(s, "mail", "correo", "outlook")) return MAIL;
        if (has(s, "gallery", "galeria", "photos", "fotos")) return GALLERY;
        if (has(s, "calendar", "calendario", "agenda")) return CALENDAR;
        return null;
    }

    private static boolean has(String s, String... keys) {
        for (String k : keys) if (s.contains(k)) return true;
        return false;
    }

    static void draw(Canvas c, Paint p, String[] g, float x, float y, float px) {
        for (int j = 0; j < g.length; j++) {
            String row = g[j];
            for (int i = 0; i < row.length(); i++) {
                if (row.charAt(i) == '#') c.drawRect(x + i * px, y + j * px, x + (i + 1) * px, y + (j + 1) * px, p);
            }
        }
    }
}
