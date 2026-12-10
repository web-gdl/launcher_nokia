package org.retrolcd.launcher;

import java.util.List;

/** Menú de todas las apps, en orden alfabético, con filtro T9 al pulsar números. */
final class MenuScreen extends ListScreen {
    interface Pick { void picked(AppRepo.App a); }

    private final Pick pick;
    private String query = "";

    MenuScreen(LcdView lcd) { this(lcd, "Menú", null); }

    MenuScreen(LcdView lcd, String title, Pick pick) {
        super(lcd, title);
        this.pick = pick;
        digitShortcuts = false;
        if (pick == null) {
            leftLabel = "Opciones";
            leftAction = (it, i) -> { if (it.app != null) lcd.push(Lists.appOptions(lcd, it.app)); };
        }
        lcd.repo.reload();
        rebuild();
    }

    private void rebuild() {
        items.clear();
        List<AppRepo.App> apps = lcd.repo.filter(query);
        for (final AppRepo.App a : apps) {
            items.add(new Item(a.label, () -> {
                if (pick != null) pick.picked(a);
                else lcd.launch(a);
            }).app(a));
        }
        sel = 0;
        first = 0;
    }

    @Override void onRefresh() { lcd.repo.reload(); rebuild(); }

    @Override String header() { return query.isEmpty() ? title : "Buscar: " + query; }
    @Override String emptyText() { return query.isEmpty() ? "(sin apps)" : "Sin resultados"; }
    @Override String softR() { return query.isEmpty() ? "Atrás" : "Borrar"; }

    @Override boolean onKey(int k, boolean repeat) {
        if (Keys.isDigit(k)) {
            if (query.length() < 20) { query += Keys.digit(k); rebuild(); }
            return true;
        }
        if ((k == Keys.SOFT_R || k == Keys.CLEAR || k == Keys.BACK) && !query.isEmpty()) {
            query = query.substring(0, query.length() - 1);
            rebuild();
            return true;
        }
        if (k == Keys.STAR || k == Keys.HASH) { query = ""; rebuild(); return true; }
        if (k == Keys.CALL) { lcd.dial(null); return true; }
        return super.onKey(k, repeat);
    }
}
