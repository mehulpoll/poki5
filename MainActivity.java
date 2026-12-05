package com.poki.device;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.util.HashMap;
import java.util.Map;

/**
 * poki device prototype: the phone pretends to be the poki charm.
 * The UI lives in assets/index.html; this activity adds native haptics,
 * shake detection (nudge) and face-down detection (sleep).
 */
public class MainActivity extends Activity implements SensorEventListener {

    private WebView web;
    private Vibrator vibrator;
    private SensorManager sensors;
    private Sensor accel;

    private long lastShakeAt = 0;
    private boolean faceDown = false;
    private long faceDownSince = 0;

    // Haptic patterns: timings (ms) and amplitudes (0-255), first entry is the initial delay.
    private static final Map<String, long[]> T = new HashMap<>();
    private static final Map<String, int[]> A = new HashMap<>();
    static {
        put("tap",       new long[]{0, 12},                           new int[]{0, 120});
        put("mood",      new long[]{0, 14},                           new int[]{0, 110});
        put("cancel",    new long[]{0, 20, 50, 20},                   new int[]{0, 90, 0, 90});
        put("loveSend",  new long[]{0, 30, 90, 40},                   new int[]{0, 170, 0, 255});
        put("loveRecv",  new long[]{0, 40, 90, 60, 380, 40, 90, 60},  new int[]{0, 150, 0, 255, 0, 150, 0, 255});
        put("missSend",  new long[]{0, 120, 120, 120, 120},           new int[]{0, 40, 80, 120, 60});
        put("missRecv",  new long[]{0, 150, 150, 150, 150, 150, 150}, new int[]{0, 30, 70, 130, 180, 110, 40});
        put("nudgeSend", new long[]{0, 60, 50, 60},                   new int[]{0, 255, 0, 255});
        put("nudgeRecv", new long[]{0, 70, 40, 70, 40, 70, 40, 140},  new int[]{0, 230, 0, 230, 0, 230, 0, 255});
        put("hugSend",   new long[]{0, 200, 90, 420},                 new int[]{0, 120, 0, 220});
        put("hugRecv",   new long[]{0, 250, 120, 250, 120, 600},      new int[]{0, 90, 0, 160, 0, 240});
        put("sleep",     new long[]{0, 120, 80, 200},                 new int[]{0, 90, 0, 40});
        put("wake",      new long[]{0, 40, 60, 40, 60, 80},           new int[]{0, 80, 0, 140, 0, 220});
    }
    private static void put(String k, long[] t, int[] a) { T.put(k, t); A.put(k, a); }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        if (Build.VERSION.SDK_INT >= 31) {
            VibratorManager vm = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            vibrator = vm.getDefaultVibrator();
        } else {
            vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        }
        sensors = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        accel = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);

        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(11, 7, 9));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.setWebViewClient(new WebViewClient());
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setHapticFeedbackEnabled(false);
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
        hideSystemBars();
    }

    private void hideSystemBars() {
        web.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (accel != null) sensors.registerListener(this, accel, SensorManager.SENSOR_DELAY_GAME);
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensors.unregisterListener(this);
        if (vibrator != null) vibrator.cancel();
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        float x = e.values[0], y = e.values[1], z = e.values[2];
        double g = Math.sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH;
        long now = System.currentTimeMillis();

        // Shake -> nudge
        if (g > 2.4 && now - lastShakeAt > 1200) {
            lastShakeAt = now;
            js("window.pokiShake && window.pokiShake()");
        }

        // Face down (screen towards the table) -> sleep; face up -> wake
        if (z < -8.0) {
            if (faceDownSince == 0) faceDownSince = now;
            if (!faceDown && now - faceDownSince > 700) {
                faceDown = true;
                js("window.pokiFaceDown && window.pokiFaceDown(true)");
            }
        } else {
            faceDownSince = 0;
            if (faceDown && z > 3.0) {
                faceDown = false;
                js("window.pokiFaceDown && window.pokiFaceDown(false)");
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) { }

    private void js(final String code) {
        web.post(() -> web.evaluateJavascript(code, null));
    }

    private void vibrate(long[] timings, int[] amps) {
        if (vibrator == null || !vibrator.hasVibrator()) return;
        vibrator.cancel();
        if (vibrator.hasAmplitudeControl()) {
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amps, -1));
        } else {
            vibrator.vibrate(VibrationEffect.createWaveform(timings, -1));
        }
    }

    /** Called from JavaScript as Android.haptic(name) / Android.hapticLevel(1..8). */
    private class Bridge {
        @JavascriptInterface
        public void haptic(String name) {
            long[] t = T.get(name);
            int[] a = A.get(name);
            if (t == null) { t = T.get("tap"); a = A.get("tap"); }
            vibrate(t, a);
        }

        @JavascriptInterface
        public void hapticLevel(int level) {
            int lv = Math.max(1, Math.min(8, level));
            int amp = 30 + lv * 28;
            long dur = 60 + lv * 8L;
            if (vibrator == null || !vibrator.hasVibrator()) return;
            if (vibrator.hasAmplitudeControl()) {
                vibrator.vibrate(VibrationEffect.createOneShot(dur, Math.min(255, amp)));
            } else {
                vibrator.vibrate(VibrationEffect.createOneShot(dur, VibrationEffect.DEFAULT_AMPLITUDE));
            }
        }
    }
}
