package dev.local.hotspot;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.os.*;
import android.view.Display;
import java.io.*;
import java.lang.reflect.Method;

/** Watch dials with the screen off stay dark.
 *
 * If a helper or the in-call UI wakes Android, power only the panel off
 * so taps and WhatsApp can run. Never change the user's brightness settings.
 *
 * app_process: Dark <id> <ui|noui>
 * Signals: /data/local/tmp/dark-<id>.release (code done), dark-<id>.abort (a real call).
 * A user power press, a user wake or a 2 h limit ends it. If the screen ever
 * stays black, pressing power (once or twice) always ends dark mode. */
public final class Dark {
    static final String DIR = "/data/local/tmp/";
    static final File PID = new File(DIR + "dark.pid");
    // Ours: application (the in-call UI), wake key (helpers). doze_stopped (19) and
    // unknown (0) can overwrite the real reason right after a wake, so they don't end
    // dark mode. Anything else (power button 1, gesture, lift, biometric...) is the user.
    static boolean userWake(int reason) { return reason > 0 && reason != 2 && reason != 6 && reason != 19; }

    // ---------------------------------------------------------------- app side (Redirect)

    /** One dark session for one dial. Null-safe helpers so every Redirect branch can call them. */
    static final class Session {
        final String id = Long.toString(System.currentTimeMillis());
        void release() { signal("release"); }
        // After a background recorder handoff the CPU lock belongs to the service.
        void recordedInBackground() { signal("background"); }
        void abort() { signal("abort"); }
        private void signal(String what) {
            new Thread(() -> {
                try { AdbShell.run("touch " + DIR + "dark-" + id + "." + what, 8000); }
                catch (Exception e) { android.util.Log.w("Hotspot123", "dark " + what + ": " + e); }
            }).start();
        }
    }

    /** Called first in onPlaceCall. Returns null if the screen is on (nothing to do). */
    static Session begin(Context c, boolean ui) {
        if (c.getSystemService(PowerManager.class).isInteractive()) return null;
        Session s = new Session();
        String apk = c.getApplicationInfo().sourceDir;
        new Thread(() -> {
            try {
                AdbShell.run("CLASSPATH=" + apk + " setsid nohup sh -c 'app_process /system/bin dev.local.hotspot.Dark "
                        + s.id + " " + (ui ? "ui" : "noui")
                        // The backlight is held off until Dark is up, about a second, so the dial does not flash the screen.
                        + " & p=$!; B=/sys/class/backlight/panel0-backlight/bl_power; i=0; while [ -d /proc/$p ] && [ $i -lt 200 ]; do read v <$B; [ $v = 4 ] || echo 4 >$B; i=$((i+1)); sleep 0.01; done; wait $p; case $(dumpsys power | grep -m1 mWakefulness=) in *Awake*) echo 0 >$B;; esac' " + ">" + DIR + "dark.log 2>&1 </dev/null & sleep 0.4", 8000); // without the pause it can die with this shell
            } catch (Exception e) { android.util.Log.w("Hotspot123", "dark start: " + e); }
        }).start();
        android.util.Log.w("Hotspot123", "dark: screen was off, " + (ui ? "ui" : "noui"));
        return s;
    }

    // ---------------------------------------------------------------- root daemon

    private static Context ctx;
    private static Object token;
    private static Method powerMode;

    static void log(String s) { System.out.println(SystemClock.elapsedRealtime() + " " + s); System.out.flush(); }

    static String sh(String cmd) {
        try {
            java.lang.Process p = new ProcessBuilder("sh", "-c", cmd).redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes()).trim();
            p.waitFor();
            return out;
        } catch (Exception e) { return ""; }
    }

    /** Panel power only; Android's display state stays ON. 0 = off, 2 = normal. */
    static void panel(int mode) throws Exception {
        if (token == null) {
            Class<?> sc = Class.forName("android.view.SurfaceControl");
            try {
                token = sc.getMethod("getInternalDisplayToken").invoke(null);
            } catch (Exception e) {
                ClassLoader cl = (ClassLoader) Class.forName("com.android.internal.os.ClassLoaderFactory")
                        .getDeclaredMethod("createClassLoader", String.class, String.class, String.class,
                                ClassLoader.class, int.class, boolean.class, String.class)
                        .invoke(null, "/system/framework/services.jar", null, null, ClassLoader.getSystemClassLoader(), 0, true, null);
                Class<?> dc = cl.loadClass("com.android.server.display.DisplayControl");
                Method load = Runtime.class.getDeclaredMethod("loadLibrary0", Class.class, String.class);
                load.setAccessible(true);
                load.invoke(Runtime.getRuntime(), dc, "android_servers");
                long[] ids = (long[]) dc.getMethod("getPhysicalDisplayIds").invoke(null);
                token = dc.getMethod("getPhysicalDisplayToken", long.class).invoke(null, ids[0]);
            }
            powerMode = sc.getMethod("setDisplayPowerMode", IBinder.class, int.class);
        }
        powerMode.invoke(null, token, mode);
    }

    /** Last wake reason (PowerManager.WAKE_REASON_*: 1 power button, 2 application, 6 wake key), or -1. */
    static int wakeReason(PowerManager pm) {
        String line = sh("dumpsys power | grep -m1 'mLastWakeUpReason:'");
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("mLastWakeUpReason: *([0-9]+)").matcher(line);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    /** A watch session (Tap Macros helper, Miles, Watch Recorder) still needs Android awake. */
    static boolean busy() {
        String[] macros = new File("/data/data/dev.local.macros/files/").list();
        // A .hangup receipt can outlive a Miles session. Only live tokens keep the panel off.
        if (macros != null) for (String f : macros)
            if (f.matches("macro-(note-)?[0-9a-f-]{36}")) return true;
        String[] rec = new File("/data/data/dev.local.watchrecorder/files/").list();
        if (rec != null) for (String f : rec) if (f.matches("[0-9a-f-]{36}")) return true;
        return !sh("for p in $(pidof app_process app_process64); do tr '\\0' ' ' </proc/$p/cmdline; echo; done | grep 'dev.local.macros.Root'").isEmpty();
    }

    public static void main(String[] a) throws Exception {
        if (a.length == 1 && a[0].equals("probe")) { // test: wake reason, display state, panel control
            Looper.prepareMainLooper();
            Class<?> at = Class.forName("android.app.ActivityThread");
            ctx = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
            PowerManager pm = ctx.getSystemService(PowerManager.class);
            log("interactive=" + pm.isInteractive() + " wakeReason=" + wakeReason(pm) + " displayState="
                    + ctx.getSystemService(DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY).getState() + " busy=" + busy());
            System.exit(0);
        }
        String id = a[0];
        boolean ui = a[1].equals("ui");
        // Take over from an earlier dark session.
        try {
            String old = new String(java.nio.file.Files.readAllBytes(PID.toPath())).trim();
            if (old.matches("[0-9]+")) sh("kill -9 " + old);
        } catch (IOException ignored) {}
        try (FileWriter w = new FileWriter(PID)) { w.write(Integer.toString(android.os.Process.myPid())); }
        File release = new File(DIR + "dark-" + id + ".release"), abort = new File(DIR + "dark-" + id + ".abort");
        File background = new File(DIR + "dark-" + id + ".background");
        log("start " + id + " " + (ui ? "ui" : "noui"));

        Looper.prepareMainLooper();
        Class<?> at = Class.forName("android.app.ActivityThread");
        ctx = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        PowerManager pm = ctx.getSystemService(PowerManager.class);
        Display display = ctx.getSystemService(DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY);

        boolean wasAwake = false, dark = false, sleepFailed = false;
        long sleptAt = -1, releasedAt = -1, busyCheck = 0, until = SystemClock.elapsedRealtime() + 2 * 3600 * 1000L;
        String end = "timeout";
        try {
            while (SystemClock.elapsedRealtime() < until) {
                long now = SystemClock.elapsedRealtime();
                boolean awake = pm.isInteractive();
                if (abort.exists()) { end = "abort (real call)"; break; }
                if (awake && !wasAwake) {
                    int reason = wakeReason(pm);
                    if (userWake(reason)) { end = "user wake (reason " + reason + ")"; break; }
                    dark = false;
                    if (sleptAt > 0 && now - sleptAt < 2500) { sleepFailed = true; log("re-woken right after sleep: stay awake, panel off"); }
                }
                if (!awake && wasAwake && (sleptAt < 0 || now - sleptAt > 3000)) { end = "user or timeout sleep"; break; }
                if (awake && !dark && display.getState() == Display.STATE_ON) {
                    Thread.sleep(40); // let the display controller finish turning the panel on
                    panel(0);
                    dark = true;
                    log("panel off");
                    if (!ui && !sleepFailed) { sh("input keyevent KEYCODE_SLEEP"); sleptAt = SystemClock.elapsedRealtime(); log("sleep (no UI needed)"); }
                }
                if (background.exists() && releasedAt < 0) { ui = false; releasedAt = now; log("background recording"); }
                if (release.exists() && releasedAt < 0) { releasedAt = now; log("released"); }
                // Done: grace for the in-call UI's wake on cancel, then sleep once nothing needs the UI.
                if (releasedAt > 0 && now - releasedAt > 2500 && now >= busyCheck) {
                    if (!(ui && busy())) { end = "done"; break; }
                    busyCheck = now + 500;
                }
                wasAwake = awake;
                Thread.sleep(25);
            }
            log("end: " + end);
            if (end.equals("done") || end.equals("timeout")) {
                if (pm.isInteractive()) { sh("input keyevent KEYCODE_SLEEP"); Thread.sleep(400); }
            } else if (pm.isInteractive() && dark) panel(2); // user or real call: show the screen
        } finally {
            background.delete();
            release.delete();
            abort.delete();
            PID.delete();
        }
        System.exit(0);
    }
}
