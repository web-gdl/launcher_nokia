package org.retrolcd.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Outline;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.BatteryManager;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.EditText;
import android.widget.LinearLayout;

/**
 * Única actividad. Sin AndroidX, sin WebView, sin servicios en segundo plano, sin red.
 * Solo escucha el tic del reloj y la batería mientras está visible.
 */
public final class MainActivity extends Activity implements KeypadView.Listener {
    private Prefs prefs;
    private LcdView lcd;
    private KeypadView keypad;
    private ToneGenerator tone;
    private boolean receiving;

    private final BroadcastReceiver ticks = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_BATTERY_CHANGED.equals(i.getAction())) readBattery(i);
            else if (AudioManager.RINGER_MODE_CHANGED_ACTION.equals(i.getAction())) readRinger();
            else if (lcd != null && lcd.atHome()) lcd.refresh();
            if (lcd != null) lcd.invalidate();
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);
        AppRepo repo = new AppRepo(this);
        repo.reload();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(Skin.body());
        int m = dp(12);

        lcd = new LcdView(this, prefs, repo);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 54f);
        lp.setMargins(m, m, m, m / 2);
        final float corner = dp(12);
        lcd.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), corner);
            }
        });
        lcd.setClipToOutline(true);
        // Marco negro brillante alrededor de la pantalla.
        android.widget.FrameLayout bezel = new android.widget.FrameLayout(this);
        int bp = dp(7);
        bezel.setPadding(bp, bp, bp, bp + dp(2));
        bezel.setBackground(Skin.bezel(corner + bp, getResources().getDisplayMetrics().density));
        bezel.addView(lcd, new android.widget.FrameLayout.LayoutParams(-1, -1));
        root.addView(bezel, lp);

        keypad = new KeypadView(this, this);
        LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 46f);
        kp.setMargins(m / 2, dp(4), m / 2, m);
        root.addView(keypad, kp);

        // Respetar el recorte de la cámara: el hueco queda como marco negro, no tapa el LCD.
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = 0, bottom = 0, left = 0, right = 0;
            if (android.os.Build.VERSION.SDK_INT >= 28 && insets.getDisplayCutout() != null) {
                android.view.DisplayCutout dc = insets.getDisplayCutout();
                top = dc.getSafeInsetTop(); bottom = dc.getSafeInsetBottom();
                left = dc.getSafeInsetLeft(); right = dc.getSafeInsetRight();
            }
            v.setPadding(left, top, right, bottom);
            return insets;
        });
        setContentView(root);
        applyKeypad();
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    void applyKeypad() {
        keypad.setVisibility(prefs.keypad() ? View.VISIBLE : View.GONE);
    }

    @Override protected void onResume() {
        super.onResume();
        if (!receiving) {
            IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
            f.addAction(Intent.ACTION_TIME_CHANGED);
            f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
            f.addAction(Intent.ACTION_BATTERY_CHANGED);
            f.addAction(AudioManager.RINGER_MODE_CHANGED_ACTION);
            Intent sticky = registerReceiver(ticks, f);
            if (sticky != null) readBattery(sticky);
            receiving = true;
        }
        readRinger();
        hideSystemBars();
        lcd.repo.reload();
        lcd.refresh();
        lcd.top().onShow();
    }

    @Override protected void onPause() {
        super.onPause();
        lcd.top().onHide();
        if (receiving) {
            unregisterReceiver(ticks);
            receiving = false;
        }
        if (tone != null) {
            tone.release();
            tone = null;
        }
    }

    boolean is24h() {
        int m = prefs.clockMode();
        return m == 0 ? android.text.format.DateFormat.is24HourFormat(this) : m == 1;
    }

    private void readRinger() {
        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (am != null) lcd.ringer = am.getRingerMode();
    }

    /**
     * Pantalla completa "inmersiva": oculta la barra de estado y la de navegación del sistema.
     * El LCD dibuja su propia barra de estado. Deslizar desde el borde las muestra un momento.
     */
    @SuppressWarnings("deprecation")
    private void hideSystemBars() {
        android.view.Window w = getWindow();
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
            android.view.WindowInsetsController c = w.getInsetsController();
            if (c != null) {
                c.hide(android.view.WindowInsets.Type.statusBars() | android.view.WindowInsets.Type.navigationBars());
                c.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    private void readBattery(Intent i) {
        int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        if (level >= 0 && scale > 0) lcd.battery = Math.round(level * 100f / scale);
        int st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        lcd.charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
    }

    /** Botón Inicio estando ya en el launcher: volver a la pantalla principal. */
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (Intent.ACTION_MAIN.equals(intent.getAction())) {
            closeContextDialogs();
            lcd.goHome();
        }
    }

    private AlertDialog dialog;

    private void closeContextDialogs() {
        if (dialog != null && dialog.isShowing()) dialog.dismiss();
        dialog = null;
    }

    @Override public void onBackPressed() {
        // Un launcher nunca se cierra con Atrás: se usa para retroceder en los menús.
        lcd.key(Keys.BACK, false);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int k = Keys.fromKeyEvent(e.getKeyCode());
        if (k == Keys.NONE || k == Keys.BACK) return super.dispatchKeyEvent(e);
        if (e.getAction() == KeyEvent.ACTION_DOWN) {
            if (e.getRepeatCount() == 0) feedback(k);
            lcd.key(k, e.getRepeatCount() > 0);
        }
        return true;
    }

    @Override public void onKeypad(int key, boolean repeat) {
        if (!repeat) feedback(key);
        lcd.key(key, repeat);
    }

    void feedback(int key) {
        if (prefs.haptic()) {
            lcd.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        }
        if (prefs.tones()) {
            try {
                if (tone == null) tone = new ToneGenerator(AudioManager.STREAM_DTMF, 60);
                int t;
                if (Keys.isDigit(key)) t = ToneGenerator.TONE_DTMF_0 + Keys.digit(key);
                else if (key == Keys.STAR) t = ToneGenerator.TONE_DTMF_S;
                else if (key == Keys.HASH) t = ToneGenerator.TONE_DTMF_P;
                else t = ToneGenerator.TONE_PROP_BEEP;
                tone.startTone(t, 90);
            } catch (RuntimeException ignored) {
                tone = null;
            }
        }
    }

    /** Cambiar el nombre del operador mostrado (vacío = el de la red). */
    void askCarrier() {
        final EditText in = new EditText(this);
        in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        in.setSingleLine(true);
        in.setText(prefs.carrier());
        in.setHint("Vacío = automático");
        dialog = new AlertDialog.Builder(this)
                .setTitle("Nombre de operador")
                .setView(in)
                .setPositiveButton("Guardar", (d, w) -> { prefs.carrier(in.getText().toString()); lcd.refresh(); })
                .setNeutralButton("Automático", (d, w) -> { prefs.carrier(""); lcd.refresh(); })
                .setNegativeButton("Cancelar", null)
                .create();
        dialog.show();
    }
}
