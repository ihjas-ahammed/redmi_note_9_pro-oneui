package dev.local.macros;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.media.AudioManager;
import android.os.*;
import android.view.Display;
import java.io.*;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs as long as a crown mode does. It blocks the touchscreen, so nothing is pressed by accident, and keeps the
 * screen black when the phone was off or only the watch dial woke it. Android is awake then, only the panel has no
 * power, and the brightness setting is never touched. The power button ends all of it and the mode at once.
 * Root helper: Panel ID APP_PID auto|black. Signals: panel-ID.wake wakes the phone in black, panel-ID.stop ends it.
 * The kernel gives the touchscreen back even if this process is killed.
 */
public final class Panel {
    static final String DIR = "/data/local/tmp/";
    private static Object token;
    private static Method power;
    private static volatile boolean button;

    static String startCommand(String apk, String id, boolean black) {
        return "CLASSPATH=" + apk + " setsid nohup app_process /system/bin dev.local.macros.Panel " + id + " " + android.os.Process.myPid()
                + (black ? " black" : " auto") + " >" + DIR + "panel.log 2>&1 </dev/null & sleep 0.4"; // it dies with this shell unless setsid ran first
    }
    private static String signal(String id, String what) {
        return "p=$(cat " + DIR + "panel.pid 2>/dev/null); [ -n \"$p\" ] && tr '\\0' ' ' </proc/$p/cmdline 2>/dev/null | grep -q 'Panel " + id
                + " ' && touch " + DIR + "panel-" + id + "." + what + " && echo sent";
    }
    static String stopCommand(String id) { return signal(id, "stop"); }
    /** Answers "sent" if the helper is there to do it. */
    static String wakeCommand(String id) { return signal(id, "wake"); }

    /** 0 is off and 2 is on. Same calls as Call Toggles' Dark, proven on this ROM. */
    private static void panel(int mode) throws Exception {
        if (token == null) {
            Class<?> sc = Class.forName("android.view.SurfaceControl");
            try { token = sc.getMethod("getInternalDisplayToken").invoke(null); }
            catch (Exception e) {
                ClassLoader cl = (ClassLoader) Class.forName("com.android.internal.os.ClassLoaderFactory")
                        .getDeclaredMethod("createClassLoader", String.class, String.class, String.class, ClassLoader.class, int.class, boolean.class, String.class)
                        .invoke(null, "/system/framework/services.jar", null, null, ClassLoader.getSystemClassLoader(), 0, true, null);
                Class<?> dc = cl.loadClass("com.android.server.display.DisplayControl");
                Method load = Runtime.class.getDeclaredMethod("loadLibrary0", Class.class, String.class);
                load.setAccessible(true);
                load.invoke(Runtime.getRuntime(), dc, "android_servers");
                long[] ids = (long[]) dc.getMethod("getPhysicalDisplayIds").invoke(null);
                token = dc.getMethod("getPhysicalDisplayToken", long.class).invoke(null, ids[0]);
            }
            power = sc.getMethod("setDisplayPowerMode", IBinder.class, int.class);
        }
        power.invoke(null, token, mode);
    }

    // Android lights the backlight about half a second before this helper can cut the panel's power: that was the flash.
    // So the backlight is held off from before the wake. Switching the screen off and on always lights it again.
    private static final File LIGHT = new File("/sys/class/backlight/panel0-backlight/bl_power");
    private static volatile boolean hold;
    private static Thread holder;

    private static void light(boolean on) {
        try (FileOutputStream f = new FileOutputStream(LIGHT)) { f.write(on ? '0' : '4'); } catch (IOException e) { log("light: " + e); }
    }
    private static void holdLight() {
        if (hold || !LIGHT.exists()) return;
        hold = true;
        holder = new Thread(() -> {
            while (hold) {
                try (FileInputStream f = new FileInputStream(LIGHT)) { if (f.read() != '4') { light(false); log("kept the light off"); } }
                catch (IOException e) { log("light: " + e); return; }
                SystemClock.sleep(3);
            }
        }, "light");
        holder.setPriority(Thread.MAX_PRIORITY);
        holder.start();
    }
    private static void freeLight(boolean lit) throws InterruptedException {
        if (!hold) return;
        hold = false;
        holder.join(200);
        if (lit) light(true);
    }

    private static void log(String s) { System.out.println(SystemClock.elapsedRealtime() + " " + s); System.out.flush(); }

    /** Blocks the touchscreen and listens to the power key. Taps made by Android's input command still work. */
    private static List<FileInputStream> guard() {
        List<FileInputStream> held = new ArrayList<>();
        File[] all = new File("/sys/class/input").listFiles((d, n) -> n.startsWith("event"));
        if (all != null) for (File f : all) {
            String name, dev = "/dev/input/" + f.getName();
            try { name = new String(java.nio.file.Files.readAllBytes(new File(f, "device/name").toPath())).trim(); }
            catch (IOException e) { continue; }
            if (name.equals("qpnp_pon")) {
                Thread t = new Thread(() -> {
                    byte[] e = new byte[24]; // struct input_event, 64-bit
                    try (DataInputStream in = new DataInputStream(new FileInputStream(dev))) {
                        while (true) {
                            in.readFully(e);
                            if (e[16] == 1 && e[17] == 0 && e[18] == 116 && e[19] == 0 && e[20] == 1) button = true;
                        }
                    } catch (IOException x) { log(name + ": " + x); }
                }, name);
                t.setDaemon(true);
                t.start();
                log("listening to " + name);
            } else if (name.equals("fts_ts") || name.matches("(?i).*(touchscreen|_ts|nvt).*")) try {
                FileInputStream in = new FileInputStream(dev);
                android.system.Os.class.getMethod("ioctlInt", FileDescriptor.class, int.class).invoke(null, in.getFD(), 0x40044590); // EVIOCGRAB
                held.add(in);
                log("blocked " + name);
            } catch (Exception e) { log("not blocked " + name + ": " + e); }
        }
        return held;
    }

    /** Whether the watch's dial, and not you, switched the screen on a moment ago. */
    private static boolean wokenByDial() throws Exception {
        String s = Root.sh("dumpsys power");
        java.util.regex.Matcher ago = java.util.regex.Pattern.compile("mLastWakeTime=\\d+ \\((\\d+) ms ago\\)").matcher(s),
                why = java.util.regex.Pattern.compile("mLastWakeReason=(\\d+)").matcher(s);
        if (!ago.find()) return false;
        int reason = why.find() ? Integer.parseInt(why.group(1)) : -1;
        log("woken " + ago.group(1) + " ms ago, reason " + reason);
        return Long.parseLong(ago.group(1)) < 12000 && ours(reason);
    }
    /** An app such as the call screen, or a wake key from a helper. 1 is the power button. */
    static boolean ours(int reason) { return reason == 2 || reason == 6; }

    /** Call Toggles' own dark helper looks after the dial only, and would fight over the panel from here on. */
    private static void endDialHelper() throws Exception {
        Root.sh("p=$(cat " + DIR + "dark.pid 2>/dev/null); [ -n \"$p\" ] && tr '\\0' ' ' </proc/$p/cmdline 2>/dev/null | grep -q 'hotspot.Dark ' && kill $p && rm -f " + DIR + "dark.pid");
    }

    // What auto-rotate was before. Kept in a file, so a helper that was killed cannot lose your setting.
    private static final File ROTATION = new File(DIR + "panel.rotation");

    private static void lockRotation() throws Exception {
        if (!ROTATION.exists()) {
            String was = Root.sh("settings get system accelerometer_rotation") + " " + Root.sh("settings get system user_rotation");
            if (!was.matches("[01] [0-3]")) return;
            try (FileWriter w = new FileWriter(ROTATION)) { w.write(was); }
        }
        Root.sh("settings put system user_rotation 0; settings put system accelerometer_rotation 0");
        log("rotation locked");
    }
    private static void freeRotation() throws Exception {
        if (!ROTATION.exists()) return;
        String[] was = new String(java.nio.file.Files.readAllBytes(ROTATION.toPath())).trim().split(" ");
        Root.sh("settings put system user_rotation " + was[1] + "; settings put system accelerometer_rotation " + was[0]);
        ROTATION.delete();
    }

    public static void main(String[] a) throws Exception {
        if (a.length != 3 || !a[0].matches("[0-9]+") || !a[1].matches("[0-9]+")) System.exit(2);
        File pid = new File(DIR + "panel.pid"), stop = new File(DIR + "panel-" + a[0] + ".stop"), wake = new File(DIR + "panel-" + a[0] + ".wake"),
                app = new File("/proc/" + a[1]);
        try (FileWriter w = new FileWriter(pid)) { w.write(Integer.toString(android.os.Process.myPid())); }
        List<FileInputStream> held = guard();
        lockRotation();
        Context c = ReplayPower.context();
        PowerManager pm = c.getSystemService(PowerManager.class);
        AudioManager audio = c.getSystemService(AudioManager.class);
        Display display = c.getSystemService(DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY);
        String end = "time limit";
        boolean dark = false, black = a[2].equals("black") || !pm.isInteractive() || wokenByDial();
        log(black ? "black" : "screen stays on");
        if (black) holdLight();
        long start = SystemClock.elapsedRealtime(), look = 0, look2 = 0;
        try {
            while (SystemClock.elapsedRealtime() - start < 2 * 3600000L) {
                long now = SystemClock.elapsedRealtime();
                if (stop.exists()) { end = "stop"; break; }
                if (button) { end = "power button"; break; }
                if (now >= look) {
                    if (!app.exists()) { end = "app gone"; break; }
                    if (audio.getMode() == AudioManager.MODE_RINGTONE) { end = "phone call"; break; } // you may want to answer
                    look = now + 500;
                }
                if (now >= look2 && now - start < 6000) { endDialHelper(); look2 = now + 1000; }
                boolean awake = pm.isInteractive();
                if (wake.exists()) {
                    wake.delete();
                    if (!awake) {
                        black = true;
                        holdLight();
                        new Thread(() -> { try { Root.sh("input keyevent KEYCODE_WAKEUP"); } catch (Exception e) { log("wake: " + e); } }).start();
                    }
                }
                if (dark && !awake) dark = false; // asleep for now
                if (black && !dark && awake && display.getState() == Display.STATE_ON) {
                    Thread.sleep(40); // let Android finish switching the panel on
                    panel(0);
                    dark = true;
                    log("dark");
                }
                Thread.sleep(25);
            }
        } finally {
            log("end: " + end);
            for (FileInputStream in : held) try { in.close(); } catch (IOException ignored) {}
            freeRotation();
            if (end.equals("power button") || end.equals("phone call")) {
                if (end.equals("power button")) Thread.sleep(450); // the press itself sends the phone to sleep: undo that
                freeLight(true);
                if (!pm.isInteractive()) Root.sh("input keyevent KEYCODE_WAKEUP"); else if (dark) panel(2);
                Root.sh("am startservice -a taken -n dev.local.macros/.WatchKeys"); // the mode ends too
            } else if (black && pm.isInteractive()) {
                Root.sh("input keyevent KEYCODE_SLEEP");
                for (int i = 0; i < 40 && display.getState() != Display.STATE_OFF; i++) Thread.sleep(50);
                Thread.sleep(300);
            }
            freeLight(pm.isInteractive());
            stop.delete();
            wake.delete();
            pid.delete();
        }
        System.exit(0);
    }
}
