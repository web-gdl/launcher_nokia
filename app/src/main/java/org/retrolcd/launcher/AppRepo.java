package org.retrolcd.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Lista de apps instaladas + búsqueda T9. Solo consulta PackageManager; nada se guarda ni se envía. */
final class AppRepo {

    static final class App {
        final String label, norm, t9;
        final ComponentName cn;

        App(String label, ComponentName cn) {
            this.label = label;
            this.cn = cn;
            this.norm = normalize(label);
            this.t9 = toT9(norm);
        }
    }

    private final Context ctx;
    private List<App> apps = Collections.emptyList();

    AppRepo(Context c) { ctx = c.getApplicationContext(); }

    List<App> all() { return apps; }

    void reload() {
        PackageManager pm = ctx.getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> res = pm.queryIntentActivities(i, 0);
        ArrayList<App> out = new ArrayList<>(res.size());
        String self = ctx.getPackageName();
        for (ResolveInfo ri : res) {
            if (ri.activityInfo == null || self.equals(ri.activityInfo.packageName)) continue;
            CharSequence l = ri.loadLabel(pm);
            out.add(new App(l == null ? ri.activityInfo.packageName : l.toString().trim(),
                    new ComponentName(ri.activityInfo.packageName, ri.activityInfo.name)));
        }
        final Collator col = Collator.getInstance();
        col.setStrength(Collator.PRIMARY);
        Collections.sort(out, (a, b) -> col.compare(a.label, b.label));
        apps = out;
    }

    App find(String flat) {
        if (flat == null || flat.isEmpty()) return null;
        ComponentName cn = ComponentName.unflattenFromString(flat);
        if (cn == null) return null;
        for (App a : apps) if (a.cn.equals(cn)) return a;
        // La actividad pudo cambiar de nombre tras una actualización: buscar por paquete.
        for (App a : apps) if (a.cn.getPackageName().equals(cn.getPackageName())) return a;
        return null;
    }

    App findPackage(String pkg) {
        if (pkg == null) return null;
        for (App a : apps) if (a.cn.getPackageName().equals(pkg)) return a;
        return null;
    }

    /** Filtra con secuencia T9: primero coincidencias al inicio de palabra, luego en cualquier parte. */
    List<App> filter(String digits) {
        if (digits == null || digits.isEmpty()) return apps;
        ArrayList<App> starts = new ArrayList<>(), inside = new ArrayList<>();
        for (App a : apps) {
            int m = match(a.t9, digits);
            if (m == 2) starts.add(a);
            else if (m == 1) inside.add(a);
        }
        starts.addAll(inside);
        return starts;
    }

    static int match(String t9, String q) {
        if (t9.startsWith(q)) return 2;
        int idx = 0;
        while ((idx = t9.indexOf(' ', idx)) >= 0) {
            idx++;
            if (t9.startsWith(q, idx)) return 2;
        }
        return t9.replace(" ", "").contains(q) ? 1 : 0;
    }

    static String normalize(String s) {
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return n.toLowerCase(Locale.ROOT);
    }

    static String toT9(String norm) {
        StringBuilder b = new StringBuilder(norm.length());
        for (int i = 0; i < norm.length(); i++) {
            char c = norm.charAt(i);
            char d;
            if (c >= '0' && c <= '9') d = c;
            else if (c >= 'a' && c <= 'c') d = '2';
            else if (c >= 'd' && c <= 'f') d = '3';
            else if (c >= 'g' && c <= 'i') d = '4';
            else if (c >= 'j' && c <= 'l') d = '5';
            else if (c >= 'm' && c <= 'o') d = '6';
            else if (c >= 'p' && c <= 's') d = '7';
            else if (c >= 't' && c <= 'v') d = '8';
            else if (c >= 'w' && c <= 'z') d = '9';
            else d = ' ';
            b.append(d);
        }
        return b.toString();
    }
}
