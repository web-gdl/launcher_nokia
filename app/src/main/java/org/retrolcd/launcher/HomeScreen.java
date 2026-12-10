package org.retrolcd.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Build;
import android.provider.AlarmClock;
import android.provider.MediaStore;
import android.telephony.SignalStrength;
import android.telephony.TelephonyManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Pantalla de inicio: operador, fecha, barra con hora, 5 accesos y teclas de función. */
final class HomeScreen extends Screen {
    private int focus = -1;
    private final AppRepo.App[] slots = new AppRepo.App[Prefs.SLOTS];
    private final Path tab = new Path();
    private String carrier = "";

    HomeScreen(LcdView lcd) {
        super(lcd);
        onRefresh();
    }

    @Override void onShow() { focus = -1; onRefresh(); }

    @Override void onRefresh() {
        Context c = lcd.act;
        if (lcd.repo.all().isEmpty()) lcd.repo.reload();
        for (int i = 0; i < Prefs.SLOTS; i++) {
            String flat = lcd.prefs.slot(i);
            if (flat == null) {
                AppRepo.App def = defaultFor(i);
                for (int j = 0; j < i && def != null; j++) if (slots[j] == def) def = null; // sin duplicados
                lcd.prefs.slot(i, def == null ? "" : def.cn.flattenToString());
                slots[i] = def;
            } else {
                slots[i] = lcd.repo.find(flat);
            }
        }
        String custom = lcd.prefs.carrier();
        String net = "";
        TelephonyManager tm = (TelephonyManager) c.getSystemService(Context.TELEPHONY_SERVICE);
        int sig = -1;
        if (tm != null) {
            try {
                net = tm.getNetworkOperatorName();
                if (net == null || net.isEmpty()) net = tm.getSimOperatorName();
                if (Build.VERSION.SDK_INT >= 28) {
                    SignalStrength ss = tm.getSignalStrength();
                    if (ss != null) sig = ss.getLevel();
                }
            } catch (RuntimeException ignored) {
                // Algunos fabricantes exigen permisos extra: simplemente no mostramos el dato.
            }
        }
        lcd.signal = sig;
        carrier = !custom.isEmpty() ? custom : (net == null || net.isEmpty() ? "Sin servicio" : net);
    }

    /** Apps predeterminadas para los huecos vacíos: teléfono, mensajes, navegador, mapas, cámara. */
    private AppRepo.App defaultFor(int i) {
        Intent in;
        switch (i) {
            case 0: in = new Intent(Intent.ACTION_DIAL); break;
            case 1: in = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING); break;
            case 2: in = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER); break;
            case 3: in = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MAPS); break;
            default: in = new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA); break;
        }
        try {
            ResolveInfo ri = lcd.act.getPackageManager().resolveActivity(in, PackageManager.MATCH_DEFAULT_ONLY);
            if (ri == null || ri.activityInfo == null || "android".equals(ri.activityInfo.packageName)) return null;
            return lcd.repo.findPackage(ri.activityInfo.packageName);
        } catch (RuntimeException e) {
            return null;
        }
    }


    @Override void draw(Canvas c, float w, float h) {
        int ink = lcd.pal.ink;

        float avail = h - LcdView.SOFT_H;
        float carrierY = avail * 0.24f + 10;
        lcd.text(c, lcd.fit(carrier, 34, w - 16), w / 2, carrierY, 34, Paint.Align.CENTER, ink);
        Date now = new Date();
        String date = new SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now);
        lcd.text(c, date, w / 2, carrierY + 24, 22, Paint.Align.CENTER, ink);

        // Barra con la hora: línea + pestaña inclinada.
        float by = Math.max(carrierY + 42, avail * 0.52f);
        String time = new SimpleDateFormat(lcd.act.is24h() ? "HH:mm" : "h:mm a", Locale.getDefault()).format(now);
        float tw = lcd.measure(time, 22);
        float tabL = Math.max(20, 234 - tw - 22);
        lcd.rect(c, 6, by, tabL + 4, by + 2, ink);
        tab.reset();
        tab.moveTo(tabL, by);
        tab.lineTo(234, by);
        tab.lineTo(234, by + 22);
        tab.lineTo(tabL + 14, by + 22);
        tab.close();
        lcd.fill.setColor(ink);
        lcd.fill.setStyle(Paint.Style.FILL);
        c.drawPath(tab, lcd.fill);
        lcd.text(c, time, 230, by + 18, 22, Paint.Align.RIGHT, lcd.pal.bg);

        // Fila de 5 accesos.
        float iy = Math.max(by + 34, avail - 50);
        float slotW = w / Prefs.SLOTS;
        for (int i = 0; i < Prefs.SLOTS; i++) {
            float cx = slotW * i + slotW / 2;
            if (slots[i] != null) lcd.appIcon(c, slots[i], cx - 12, iy, 24, ink);
            else lcd.text(c, "+", cx, iy + 20, 24, Paint.Align.CENTER, ink);
            if (i == focus) lcd.frame(c, cx - 17, iy - 5, cx + 17, iy + 29, 2, ink);
        }
        if (focus >= 0) {
            String label = slots[focus] != null ? slots[focus].label : "Vacío: OK para elegir";
            lcd.text(c, lcd.fit(label, 18, w - 8), w / 2, iy + 44, 18, Paint.Align.CENTER, ink);
        }
    }

    @Override String softL() { return "Ir a"; }
    @Override String softC() { return focus >= 0 ? "Abrir" : "Menú"; }
    @Override String softR() { return "Ajustes"; }

    @Override boolean onKey(int k, boolean repeat) {
        if (Keys.isDigit(k) || k == Keys.STAR || k == Keys.HASH) {
            DialScreen d = new DialScreen(lcd);
            lcd.push(d);
            d.onKey(k, false);
            return true;
        }
        switch (k) {
            case Keys.LEFT: focus = focus <= 0 ? Prefs.SLOTS - 1 : focus - 1; return true;
            case Keys.RIGHT: focus = focus < 0 || focus >= Prefs.SLOTS - 1 ? 0 : focus + 1; return true;
            case Keys.DOWN: if (focus < 0) focus = 0; return true;
            case Keys.UP: focus = -1; return true;
            case Keys.OK:
                if (focus >= 0) openSlot(focus);
                else lcd.push(new MenuScreen(lcd));
                return true;
            case Keys.SOFT_L: lcd.push(Lists.goTo(lcd)); return true;
            case Keys.SOFT_R: lcd.push(Lists.settings(lcd)); return true;
            case Keys.CALL: lcd.dial(null); return true;
            case Keys.END: case Keys.BACK: case Keys.CLEAR: focus = -1; return true;
            default: return false;
        }
    }

    private void openSlot(int i) {
        if (slots[i] != null) lcd.launch(slots[i]);
        else lcd.push(Lists.pickApp(lcd, i));
    }

    private int slotAt(float x, float y, float w, float h) {
        float avail = h - LcdView.SOFT_H;
        float iy = Math.max(Math.max(avail * 0.24f + 52, avail * 0.52f) + 34, avail - 50);
        if (y < iy - 12 || y > iy + 36) return -1;
        return Math.min(Prefs.SLOTS - 1, Math.max(0, (int) (x / (w / Prefs.SLOTS))));
    }

    @Override void onTap(float x, float y, float w, float h) {
        int s = slotAt(x, y, w, h);
        if (s >= 0) { focus = s; openSlot(s); return; }
        if (y < h * 0.6f && y > 20) lcd.start(new Intent(AlarmClock.ACTION_SHOW_ALARMS));
    }

    @Override void onLongTap(float x, float y, float w, float h) {
        int s = slotAt(x, y, w, h);
        if (s >= 0) lcd.push(Lists.pickApp(lcd, s));
        else lcd.push(Lists.settings(lcd));
    }

    @Override void onSwipe(int dir) {
        if (dir == Keys.UP) lcd.push(new MenuScreen(lcd));
    }
}
