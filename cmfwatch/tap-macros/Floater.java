package dev.local.macros;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;

/**
 * The floating pill (like a screen recorder's): countdown, then "REC 0:07 [Stop]" or "Playing 0:03 [Stop]".
 * It lives as an overlay window so it survives the app going to the background. The Stop tap itself
 * is recorded by the kernel-level recorder, which drops the last contact (see Root.save).
 */
public class Floater extends Service {
    static final String STOP_CMD = "touch /data/local/tmp/macro.stop; chmod 666 /data/local/tmp/macro.stop";
    static boolean running;

    final Handler ui = new Handler(Looper.getMainLooper());
    WindowManager wm;
    WindowManager.LayoutParams layout;
    LinearLayout pill;
    GroupRecorder group;
    TextView dot, label, stop, switchAudio;
    String mode, name, dialCode;
    boolean switching;
    long t0;
    boolean active, stopping;
    String prevTouches = "0";

    static String rootCmd(Context c, String args) {
        // setsid: otherwise adbd kills the helper's process group when this one-shot shell exits.
        // The legacy shell: service has a tty, whose hangup would also kill a helper that has not yet detached.
        return "CLASSPATH=" + c.getPackageCodePath() + " setsid nohup app_process /system/bin dev.local.macros.Root " + args
                + " >/data/local/tmp/macro.log 2>&1 </dev/null & sleep 1";   // sleep: let setsid detach before the tty hangs up
    }

    private static final android.os.Handler LATER = new android.os.Handler(android.os.Looper.getMainLooper());
    private static final Object CODES = new Object();
    /** Call Toggles keeps its own list of codes that run without a call. Without this the first dial of a new one was a real call. */
    private static void codesChanged(Context c) {
        String apk = c.getApplicationInfo().sourceDir;
        LATER.removeCallbacksAndMessages(CODES);
        LATER.postDelayed(() -> new Thread(() -> {
            try { AdbShell.run("CLASSPATH=" + apk + " app_process /system/bin dev.local.macros.Root codes"); }
            catch (java.io.IOException e) { android.util.Log.w("TapMacros", "codes: " + e); }
        }, "codes").start(), CODES, 700);
    }

    static boolean writeMeta(Context c, String name, java.util.Properties p) {
        File dir = macroDir(c);
        File tmp = new File(dir, name + ".pending");
        boolean newCode = !p.getProperty("number", "").equals(readMeta(c, name).getProperty("number", ""));
        try {
            try (java.io.Writer w = new java.io.OutputStreamWriter(new java.io.FileOutputStream(tmp), "UTF-8")) {
                p.store(w, null);
            }
            if (!tmp.renameTo(new File(dir, name + ".meta"))) throw new java.io.IOException("rename failed");
            if (newCode) codesChanged(c);
            return true;
        } catch (java.io.IOException e) {
            tmp.delete();
            Toast.makeText(c, "Could not save macro settings", Toast.LENGTH_LONG).show();
            return false;
        }
    }

    static File macroDir(Context c) { File d = new File(c.getFilesDir(), "macros"); d.mkdirs(); d.setExecutable(true, false); return d; }

    static boolean taken(Context c, String name) {
        File dir = macroDir(c);
        return new File(dir, name + ".mac").exists() || new File(dir, name + ".meta").exists();
    }

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (running || i == null) return START_NOT_STICKY;
        running = true;
        mode = i.getStringExtra("mode");
        name = i.getStringExtra("name");
        int count = i.getIntExtra("count", 3);
        if (mode.equals("group")) {
            build();
            group = new GroupRecorder(this, i);
            group.open();
            return START_NOT_STICKY;
        }
        if (!mode.equals("record")) {
            java.util.Properties meta = readMeta(this, name);
            dialCode = meta.getProperty("number", "");
            Handoff.request(name).delete();
            try { count = Integer.parseInt(meta.getProperty("countdown", "3")); } catch (NumberFormatException ignored) { }
        }
        build();
        countdown(count);
        return START_NOT_STICKY;
    }

    void build() {
        wm = getSystemService(WindowManager.class);
        pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(14), dp(6), dp(6), dp(6));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xEE1C1C1E);
        bg.setCornerRadius(dp(26));
        pill.setBackground(bg);
        dot = new TextView(this); dot.setText("●"); dot.setTextColor(0xFFFF453A); dot.setTextSize(16);
        label = new TextView(this); label.setTextColor(0xFFFFFFFF); label.setTextSize(15);
        label.setPadding(dp(8), 0, dp(14), 0);
        stop = new TextView(this);
        stop.setText("Stop"); stop.setTextColor(0xFFFFFFFF); stop.setTextSize(14); stop.setGravity(Gravity.CENTER);
        stop.setPadding(dp(16), dp(10), dp(16), dp(10));
        stop.setMinHeight(dp(44));
        stop.setTextColor(0xFF260502);
        GradientDrawable sb = new GradientDrawable();
        sb.setColor(0xFFFF8177); sb.setCornerRadius(dp(22));
        stop.setBackground(sb);
        stop.setOnClickListener(v -> stopNow());
        switchAudio = new TextView(this);
        switchAudio.setText(Main.WATCH);
        switchAudio.setTextSize(13);
        switchAudio.setTextColor(0xFF84E4B5);
        switchAudio.setGravity(Gravity.CENTER);
        switchAudio.setPadding(dp(6), 0, dp(10), 0);
        switchAudio.setMinHeight(dp(44));
        switchAudio.setVisibility(View.GONE);
        switchAudio.setOnClickListener(v -> {
            if (stopping || switching) return;
            try {
                if (!Handoff.request(name).createNewFile()) throw new java.io.IOException();
                switching = true;
                switchAudio.setVisibility(View.GONE);
                label.setText("Dial " + dialCode + " on watch");
            } catch (java.io.IOException e) {
                Toast.makeText(this, "Could not request watch audio", Toast.LENGTH_SHORT).show();
            }
        });
        pill.addView(dot); pill.addView(label);
        pill.addView(switchAudio, new LinearLayout.LayoutParams(-2, -2, 1));
        pill.addView(stop);
        layout = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.TRANSLUCENT);
        layout.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        layout.y = dp(36);
        if (mode.equals("play")) layout.setFitInsetsTypes(0);
        wm.addView(pill, layout);
    }

    void countdown(final int n) {
        if (n == 0) { begin(); return; }
        dot.setTextColor(0xFFFFD60A);
        label.setText((mode.equals("record") ? "Recording in " : "Playing in ") + n);
        stop.setText("Cancel");
        ui.postDelayed(() -> { if (!stopping) countdown(n - 1); }, 1000);
    }

    static java.util.Properties readMeta(Context c, String name) {
        java.util.Properties p = new java.util.Properties();
        File f = new File(macroDir(c), name + ".meta");
        if (f.exists()) try (java.io.Reader r = new java.io.InputStreamReader(new java.io.FileInputStream(f), "UTF-8")) { p.load(r); } catch (Exception ignored) { }
        return p;
    }

    static void openApp(String pkg, String act, boolean fresh) throws Exception {
        // open the app like a user would, wait until it has focus, then let it finish drawing,
        // so that recording and replay both start from the same settled screen
        if (!fresh && pkg.equals(Root.parseFocus(AdbShell.run("dumpsys window | grep -m1 mCurrentFocus")))) return;
        AdbShell.run(Root.launchCommand(pkg, act, fresh));
        for (int i = 0; i < 40; i++) {
            if (AdbShell.run("dumpsys window | grep -m1 mCurrentFocus").contains(pkg)) break;
            Thread.sleep(300);
        }
        Thread.sleep(1500);
    }

    void begin() {
        final boolean rec = mode.equals("record");
        final File f = new File(macroDir(this), name + ".mac");
        final java.util.Properties meta = readMeta(this, name);
        final String pkg = meta.getProperty("pkg"), act = meta.getProperty("act"), appLabel = meta.getProperty("label", pkg);
        final boolean fresh = !"0".equals(meta.getProperty("fresh", "1"));
        final int height = wm.getCurrentWindowMetrics().getBounds().height();
        dot.setTextColor(0xFFFFD60A);
        stop.setText("Cancel");
        label.setText(pkg != null && rec ? "Opening " + appLabel + "\u2026" : "Starting\u2026");
        new Thread(() -> {
            try {
                final int playbackY = rec ? layout.y : PlaybackPosition.choose(
                        f, height, dp(36), dp(60), dp(96), dp(24));
                AdbShell.run("rm -f /data/local/tmp/macro.stop");
                if (pkg != null && rec) {
                    openApp(pkg, act, fresh);
                }
                if (stopping) return;
                ui.post(() -> {
                    if (stopping || !running) return;
                    if (layout.y != playbackY) {
                        layout.y = playbackY;
                        wm.updateViewLayout(pill, layout);
                    }
                    if (!rec) live(false);
                });
                // show white dots where the replay touches, so a macro that "does nothing" can be diagnosed
                if (!rec) { prevTouches = AdbShell.run("settings get system show_touches").trim(); AdbShell.run("settings put system show_touches 1"); }
                String launch = rootCmd(this, rec ? "record " + f.getAbsolutePath() : "run " + name + " 0");
                if (rec) AdbShell.run("rm -f /data/local/tmp/macro.log");
                android.util.Log.w("Floater", "launch: " + AdbShell.run(launch));
                if (rec) {
                    boolean ready = false;
                    for (int i = 0; i < 50 && !ready; i++) {
                        ready = AdbShell.run("cat /data/local/tmp/macro.log").contains("recording /dev/input/");
                        if (!ready) Thread.sleep(100);
                    }
                    if (stopping) { AdbShell.run(STOP_CMD); return; }
                    if (!ready) throw new java.io.IOException("Recorder did not start");
                    ui.post(() -> { if (!stopping && running) live(true); });
                }
                Thread.sleep(2000);
                while (true) {
                    String r = AdbShell.run("ps -A -o ARGS | grep -c '[R]oot " + (rec ? "record" : "run") + "'");
                    if (r.trim().equals("0")) break;
                    Thread.sleep(500);
                }
            } catch (Exception e) {
                android.util.Log.e("Floater", "helper failed", e);
                ui.post(() -> Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
            if (!rec) {
                try { AdbShell.run("settings put system show_touches " + (prevTouches.equals("1") ? "1" : "0")); } catch (Exception ignored) { }
            }
            ui.post(() -> finish(rec, f));
        }).start();
    }

    void live(boolean rec) {
        active = true; t0 = System.currentTimeMillis();
        dot.setTextColor(rec ? 0xFFFF8177 : 0xFF84E4B5);
        if (!rec && !dialCode.isEmpty()) switchAudio.setVisibility(View.VISIBLE);
        stop.setText(rec ? "Stop & save" : "Stop");
        tick();
    }

    void tick() {
        if (!active || stopping) return;
        long s = (System.currentTimeMillis() - t0) / 1000;
        String time = (s / 60) + ":" + String.format("%02d", s % 60);
        if (switching) label.setText(Handoff.request(name).exists() ? "Dial " + dialCode + " on watch" : "Watch  " + time);
        else if (switchAudio.getVisibility() == View.VISIBLE) label.setText(time);
        else label.setText((mode.equals("record") ? "REC " : "Playing ") + time);
        ui.postDelayed(this::tick, 500);
    }

    void stopNow() {
        if (stopping) return;
        stopping = true;
        switchAudio.setVisibility(View.GONE);
        label.setText(active ? (mode.equals("record") ? "Saving…" : "Stopping…") : "Cancelled");
        stop.setVisibility(View.GONE);
        if (!active) { finish(false, null); return; }
        new Thread(() -> { try { AdbShell.run(STOP_CMD); } catch (Exception ignored) { } }).start();
    }

    void finish(boolean rec, File f) {
        String msg;
        if (rec) {
            boolean ok = f != null && f.exists();
            msg = ok ? "Saved \"" + name + "\"" : "Nothing recorded";
            if (!ok) new File(macroDir(this), name + ".meta").delete();
        }
        else msg = stopping ? "Stopped" : "Finished";
        if (switching && Handoff.request(name).exists()) {
            Handoff.request(name).delete();
            if (!stopping) msg = "Watch audio did not connect";
        }
        if (stopping && !active) msg = "Cancelled";
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        dismiss();
    }

    void dismiss() {
        try { wm.removeView(pill); } catch (Exception ignored) { }
        running = false;
        active = false;
        stopSelf();
    }

    @Override public void onDestroy() {
        running = false;
        if (group != null) group.close();
        if (pill != null && pill.isAttachedToWindow()) wm.removeView(pill);
        super.onDestroy();
    }
}
