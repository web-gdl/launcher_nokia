package org.retrolcd.launcher;

import android.content.Intent;
import android.net.Uri;
import android.provider.AlarmClock;
import android.provider.MediaStore;
import android.provider.Settings;

/** Menús fijos: "Ir a", Ajustes, accesos de inicio, temas, opciones de una app. */
final class Lists {
    private Lists() {}

    private static Intent selector(String category) {
        return Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category);
    }

    static ListScreen goTo(final LcdView lcd) {
        ListScreen l = new ListScreen(lcd, "Ir a");
        l.add(new ListScreen.Item("Teléfono", () -> lcd.dial(null)).glyph(Glyphs.PHONE));
        l.add(new ListScreen.Item("Mensajes", () -> lcd.start(selector(Intent.CATEGORY_APP_MESSAGING))).glyph(Glyphs.SMS));
        l.add(new ListScreen.Item("Contactos", () -> lcd.start(selector(Intent.CATEGORY_APP_CONTACTS))).glyph(Glyphs.CONTACT));
        l.add(new ListScreen.Item("Cámara", () -> lcd.start(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))).glyph(Glyphs.CAMERA));
        l.add(new ListScreen.Item("Alarmas", () -> lcd.start(new Intent(AlarmClock.ACTION_SHOW_ALARMS))).glyph(Glyphs.CLOCK));
        l.add(new ListScreen.Item("Calendario", () -> lcd.start(selector(Intent.CATEGORY_APP_CALENDAR))).glyph(Glyphs.CALENDAR));
        l.add(new ListScreen.Item("Calculadora", () -> lcd.start(selector(Intent.CATEGORY_APP_CALCULATOR))).glyph(Glyphs.CALC));
        l.add(new ListScreen.Item("Música", () -> lcd.start(selector(Intent.CATEGORY_APP_MUSIC))).glyph(Glyphs.MUSIC));
        l.add(new ListScreen.Item("Serpiente", () -> lcd.push(new SnakeScreen(lcd))).glyph(Glyphs.SNAKE));
        l.add(new ListScreen.Item("Todas las apps", () -> lcd.push(new MenuScreen(lcd))).glyph(Glyphs.APPS));
        l.add(new ListScreen.Item("Ajustes del teléfono", () -> lcd.start(new Intent(Settings.ACTION_SETTINGS))).glyph(Glyphs.GEAR));
        return l;
    }

    private static String yesNo(boolean b) { return b ? "Sí" : "No"; }

    static ListScreen settings(final LcdView lcd) {
        final Prefs p = lcd.prefs;
        ListScreen l = new ListScreen(lcd, "Ajustes");
        l.add(new ListScreen.Item("Tema", () -> lcd.push(themes(lcd))).value(() -> Palette.get(p.theme()).name));
        l.add(new ListScreen.Item("Accesos de inicio", () -> lcd.push(slots(lcd, null))));
        l.add(new ListScreen.Item("Teclado en pantalla", () -> { p.keypad(!p.keypad()); lcd.act.applyKeypad(); })
                .value(() -> yesNo(p.keypad())));
        l.add(new ListScreen.Item("Tonos de teclas", () -> p.tones(!p.tones())).value(() -> yesNo(p.tones())));
        l.add(new ListScreen.Item("Vibración", () -> p.haptic(!p.haptic())).value(() -> yesNo(p.haptic())));
        l.add(new ListScreen.Item("Iconos", () -> { p.realIcons(!p.realIcons()); lcd.clearIconCache(); })
                .value(() -> p.realIcons() ? "Reales" : "Pixel"));
        l.add(new ListScreen.Item("Retícula LCD", () -> p.grid(!p.grid())).value(() -> yesNo(p.grid())));
        l.add(new ListScreen.Item("Formato de hora", () -> p.clockMode((p.clockMode() + 1) % 3))
                .value(() -> p.clockMode() == 0 ? "Sistema" : (p.clockMode() == 1 ? "24 h" : "12 h")));
        l.add(new ListScreen.Item("Nombre de operador", () -> lcd.act.askCarrier())
                .value(() -> p.carrier().isEmpty() ? "Auto" : p.carrier()));
        l.add(new ListScreen.Item("Launcher predeterminado", () -> {
            if (!lcd.start(new Intent(Settings.ACTION_HOME_SETTINGS))) lcd.start(new Intent(Settings.ACTION_SETTINGS));
        }));
        l.add(new ListScreen.Item("Ajustes del teléfono", () -> lcd.start(new Intent(Settings.ACTION_SETTINGS))));
        l.add(new ListScreen.Item("Acerca de", () -> lcd.push(about(lcd))));
        l.digitShortcuts = true;
        return l;
    }

    static ListScreen themes(final LcdView lcd) {
        ListScreen l = new ListScreen(lcd, "Tema");
        for (int i = 0; i < Palette.ALL.length; i++) {
            final int idx = i;
            l.add(new ListScreen.Item(Palette.ALL[i].name, () -> lcd.setPalette(idx))
                    .value(() -> lcd.prefs.theme() == idx ? "*" : ""));
        }
        l.sel = lcd.prefs.theme();
        return l;
    }

    /**
     * Lista de los 5 accesos. Si {@code assign} no es null, elegir un hueco le asigna esa app;
     * si es null, elegir un hueco abre el selector de apps.
     */
    static ListScreen slots(final LcdView lcd, final AppRepo.App assign) {
        final ListScreen l = new ListScreen(lcd, assign == null ? "Accesos de inicio" : "Fijar en hueco");
        for (int i = 0; i < Prefs.SLOTS; i++) {
            final int idx = i;
            l.add(new ListScreen.Item("Hueco " + (i + 1), () -> {
                if (assign != null) {
                    lcd.prefs.slot(idx, assign.cn.flattenToString());
                    lcd.pop(2);
                    lcd.refresh();
                    lcd.notice("Fijada");
                } else {
                    lcd.push(pickApp(lcd, idx));
                }
            }).value(() -> {
                AppRepo.App a = lcd.repo.find(lcd.prefs.slot(idx));
                return a == null ? "-" : lcd.fit(a.label, 18, 120);
            }));
        }
        if (assign == null) {
            l.leftLabel = "Vaciar";
            l.leftAction = (it, i) -> { lcd.prefs.slot(i, ""); lcd.refresh(); lcd.notice("Vaciado"); };
        }
        return l;
    }

    static MenuScreen pickApp(final LcdView lcd, final int slot) {
        return new MenuScreen(lcd, "Hueco " + (slot + 1), a -> {
            lcd.prefs.slot(slot, a.cn.flattenToString());
            lcd.pop();
            lcd.refresh();
            lcd.notice("Guardado");
        });
    }

    static ListScreen appOptions(final LcdView lcd, final AppRepo.App app) {
        ListScreen l = new ListScreen(lcd, app.label);
        l.add(new ListScreen.Item("Abrir", () -> lcd.launch(app)));
        l.add(new ListScreen.Item("Fijar en inicio", () -> lcd.push(slots(lcd, app))));
        l.add(new ListScreen.Item("Info de la app", () -> lcd.start(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", app.cn.getPackageName(), null)))));
        return l;
    }

    static TextScreen about(LcdView lcd) {
        return new TextScreen(lcd, "Acerca de",
                "Retro LCD Launcher 1.0\n\n"
                        + "Sin permisos. Sin acceso a internet. Sin anuncios, analíticas ni registros.\n\n"
                        + "Tus ajustes se guardan solo en este teléfono.\n\n"
                        + "Teclas: números en Menú = búsqueda T9. * o # borra la búsqueda. "
                        + "En inicio, los números abren el marcador.\n\n"
                        + "Fuente VT323 (SIL Open Font License 1.1).");
    }
}
