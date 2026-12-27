package dev.local.macros;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import java.io.IOException;

/**
 * The phone's side of a crown mode: touch is blocked while it runs, the screen stays black if it was off, and the
 * phone is put back as it was afterwards. The power button gives everything back at once.
 */
final class Screen {
    private static long blackEnded = -100000; // a mode turned back on within seconds goes on in black
    private final Context c;
    private final String panel = Long.toString(System.currentTimeMillis());
    private final boolean black;
    private final Thread start;
    private View awake;
    private volatile boolean taken;

    Screen(Context c) {
        this.c = c;
        black = !on() || SystemClock.elapsedRealtime() - blackEnded < 12000;
        start = new Thread(() -> {
            try { AdbShell.run(Panel.startCommand(c.getPackageCodePath(), panel, black)); }
            catch (IOException e) { Log.w("Screen", "guard: " + e); }
        }, "screen-guard");
        start.start();
        if (!Settings.canDrawOverlays(c)) return;
        TextView v = new TextView(c); // keeps the screen on, which it must be to be read
        v.setText("Watch control · power button gives touch back");
        v.setTextColor(Color.WHITE);
        v.setTextSize(12);
        float d = c.getResources().getDisplayMetrics().density;
        v.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(0xFF202124);
        shape.setCornerRadius(20 * d);
        v.setBackground(shape);
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        awake = v;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-2, -2,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        p.y = (int) (48 * d);
        p.alpha = 0.75f;
        c.getSystemService(WindowManager.class).addView(awake, p);
    }

    private boolean on() { return c.getSystemService(PowerManager.class).isInteractive(); }

    /** Awake and unlocked, so there is a screen to read. */
    boolean usable() { return on() && !c.getSystemService(KeyguardManager.class).isKeyguardLocked(); }

    /** Wakes the phone in black if it is off and lets your lock widget open it. False when it stays locked. Not on the main thread. */
    boolean prepare() throws IOException, InterruptedException {
        if (usable()) return true;
        start.join(8000);
        if (!on()) {
            if (!AdbShell.run(Panel.wakeCommand(panel)).contains("sent")) { // the helper is gone: start another
                Log.w("Screen", "the screen helper was gone");
                AdbShell.run(Panel.startCommand(c.getPackageCodePath(), panel, true));
                wait(() -> false, 700);
                AdbShell.run(Panel.wakeCommand(panel));
            }
            if (!wait(this::on, 4000)) { // a lit screen is better than none
                Log.w("Screen", "the screen helper did not wake the phone");
                AdbShell.run("input keyevent KEYCODE_WAKEUP");
                wait(this::on, 2000);
            }
        }
        // Your lock widget opens it when it is set to off. It also does so by itself when the screen turns on,
        // but not if the screen was already on or a call was still ending, so ask.
        if (LockWidget.skipping(c)) c.startForegroundService(new Intent(c, UnlockService.class).setAction(UnlockService.NOW));
        else AdbShell.run("wm dismiss-keyguard");
        if (wait(this::usable, 9000)) return true;
        Log.w("Screen", "still locked, on " + on() + ", widget off " + LockWidget.skipping(c));
        return false;
    }

    private interface Check { boolean ok(); }
    private static boolean wait(Check check, long ms) throws InterruptedException {
        long until = SystemClock.elapsedRealtime() + ms;
        while (!check.ok()) { if (SystemClock.elapsedRealtime() > until) return false; Thread.sleep(80); }
        return true;
    }

    /** You pressed the power button: the phone is yours, as it is now. */
    void taken() { taken = true; }

    /** On the main thread, when the mode ends. */
    void release() {
        if (awake != null) c.getSystemService(WindowManager.class).removeView(awake);
        awake = null;
    }

    /** Home, then back to sleep if the phone was off. Not on the main thread. */
    void leave(boolean home) {
        if (taken) return;
        try {
            if (home) AdbShell.run("input keyevent KEYCODE_HOME");
            start.join(8000);
            boolean was = black || AdbShell.run("grep -c ' black$' " + Panel.DIR + "panel.log").trim().equals("1");
            if (was) blackEnded = SystemClock.elapsedRealtime();
            AdbShell.run(Panel.stopCommand(panel));
        } catch (IOException | InterruptedException e) { Log.w("Screen", e); }
    }
}
