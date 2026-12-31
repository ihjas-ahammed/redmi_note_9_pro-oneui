package dev.local.macros;

import android.app.*;
import android.content.*;
import android.os.*;
import android.util.Log;
import java.io.File;
import java.nio.file.*;

/**
 * Tells Call Toggles whether a text box is open, so that a number dialled on the watch is typed and not called.
 * It reads the file "keypad" as root, like the macros' codes, and hands a word over by starting WatchKeys with "dial".
 * The file holds: 1 (open), 2 (closed) or 3 (closed, but a dial of 1 is ours), our process, and when it closed. Emergency numbers never get here.
 */
final class KeypadLink {
    private static final long AFTER = 60000; // a word dialled just after the box closed must not become a call
    private static final int TOGGLES = 25;   // the first Call Toggles that knows this
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static java.util.function.Supplier<WatchMode> mode = () -> null;
    private static Context c;
    private static String written = "";
    private static boolean wasOpen;
    private static volatile boolean linked; // Call Toggles is new enough and root works
    private static long closedAt = -AFTER;
    private static final Runnable look = KeypadLink::look;

    static boolean on(Context c) { return c.getSharedPreferences("typing", 0).getBoolean("keypad", true); }
    static void on(Context c, boolean yes) { c.getSharedPreferences("typing", 0).edit().putBoolean("keypad", yes).apply(); }

    /** Main thread. Call when a mode starts. */
    static void start(Context from, java.util.function.Supplier<WatchMode> now) {
        c = from.getApplicationContext();
        mode = now;
        Speller.keypad = null;
        linked = false;
        // Text boxes get the crown's letters until this is sure to work: without it a dialled word would be a real call.
        new Thread(() -> {
            try {
                if (c.getPackageManager().getPackageInfo("dev.local.hotspot", 0).getLongVersionCode() < TOGGLES) throw new Exception("Call Toggles is too old");
                String seen = AdbShell.run("[ -d " + c.getFilesDir() + " ] && echo ready").trim();
                if (!seen.equals("ready")) throw new Exception("no root: " + seen);
                linked = true;
                if (on(c)) Speller.keypad = digits -> Typing.words(c).keypad(digits);
                Log.w("Keypad", "ready");
            } catch (Exception e) { Log.w("Keypad", "off: " + e); }
        }, "keypad").start();
        main.removeCallbacks(look);
        look();
    }

    /** Main thread. The mode is over. */
    static void stop() { mode = () -> null; main.removeCallbacks(look); look(); main.removeCallbacks(look); }

    private static void look() {
        WatchMode m = mode.get();
        boolean open = Speller.keypad != null && m != null && m.typing();
        if (open) write("1 " + android.os.Process.myPid() + " 0");
        else {
            if (wasOpen) closedAt = SystemClock.elapsedRealtime();
            write((linked && m != null && m.one() ? "3 " : "2 ") + android.os.Process.myPid() + " " + closedAt);
        }
        wasOpen = open;
        KeypadFace.want(c, open && m.writing());
        main.postDelayed(look, 250);
    }

    private static void write(String s) {
        if (s.equals(written)) return;
        try {
            Path to = new File(c.getFilesDir(), "keypad").toPath(), part = new File(c.getFilesDir(), "keypad.new").toPath();
            Files.write(part, (s + "\n").getBytes());
            Files.move(part, to, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            written = s;
        } catch (java.io.IOException e) { Log.w("Keypad", e.toString()); }
    }

    /** From Call Toggles, through root. */
    static void dial(Context from, String channel, String digits) {
        if (digits == null || !digits.matches("[0-9*#]{1,40}")) return;
        WatchMode m = mode.get();
        if (m != null && (m.typing() || digits.equals("1") && m.one())) { m.dial(digits); return; }
        NotificationManager nm = from.getSystemService(NotificationManager.class);
        nm.cancel(51);
        nm.notify(51, new Notification.Builder(from, channel).setSmallIcon(android.R.drawable.stat_sys_data_bluetooth).setTimeoutAfter(10000)
                .setContentTitle("Nothing was called").setContentText((digits.length() < 10 ? digits + " is not a code" : "Not a code") + ", and no text box is open.").build());
    }

    /** Root test: behaves as if a text box had been open and just closed. */
    static void test(Context from) {
        c = from.getApplicationContext();
        wasOpen = true;
        stop();
    }
}
