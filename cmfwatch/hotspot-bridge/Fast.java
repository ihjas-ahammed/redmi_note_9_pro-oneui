package dev.local.hotspot;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.telephony.TelephonyManager;
import android.util.Log;
import android.view.KeyEvent;
import android.widget.Toast;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Shortcuts that need no call audio: end the call at once, then do the work. The call used to stay open
 * until the work was done, which paused music and left time for the call screen.
 * Codes are remembered, because looking one up takes longer than the call should last.
 */
final class Fast {
    private static final String TAG = "Hotspot123", DIR = "/data/data/dev.local.macros/files/macros";
    // Macros with any of these talk through the watch and need the call.
    private static final String NEEDS_CALL = "script|watchaudio|watchplay|watchmic|recorder|milesjid|milestext";
    private static volatile CountDownLatch hidden = new CountDownLatch(1);

    /** The call screen filter has been told this is a shortcut, so ending the call shows nothing. */
    static void delivered() { hidden.countDown(); }

    // Tap Macros' keyboard. While one of its text boxes is open, every number dialled on the watch is text for it.
    private static final String BOX = "/data/data/dev.local.macros/files/keypad"; // written by its KeypadLink

    /** True if this dial is a word. The box is open, or closed less than a minute ago: then it is dropped, never called. */
    private static boolean word(Context c, String code) {
        if (code == null || !code.matches("[0-9*#]{1,40}")) return false;
        if (code.matches("[*#]+")) return true; // delete or send, never somebody's number: with no box open it only shows a card
        if (code.contains("##") && fromWatch(code)) return true; // the start of a number in a text, whatever its length
        java.util.concurrent.FutureTask<Boolean> ask = new java.util.concurrent.FutureTask<>(() -> {
            // The file counts only while the process that wrote it runs.
            String[] s = AdbShell.run("read s p t < " + BOX + " && grep -q '^dev.local.macros' /proc/$p/cmdline && echo \"box $s $t\"", 2000).trim().split(" ");
            if (s.length != 3 || !s[0].equals("box")) return false;
            if (emergency(c, code)) return false;
            if (s[1].equals("1")) return true;
            if (s[1].equals("3") && code.equals("1")) return true; // 66 is on, where 1 is search, write or actions
            // Closed: only what is no shortcut of any kind and too short for somebody's number.
            return SystemClock.elapsedRealtime() - Long.parseLong(s[2]) < 60000 && (code.length() < 10 || pressed(code))
                    && !code.startsWith("00") && !code.equals("1") && !code.equals("8")
                    && Redirect.commandFor(Uri.fromParts("tel", code, null), "") == null
                    && !java.util.Arrays.asList(store(c).getString("all", code).split(",")).contains(code);
        });
        new Thread(ask, "word?").start();
        try { return ask.get(2500, TimeUnit.MILLISECONDS); }
        catch (Exception e) { Log.w(TAG, "word: " + e); return false; }
    }

    /** Keys pressed several times each, as in 4433555555666 (hello): a word and hardly a phone number. */
    static boolean pressed(String code) {
        if (!code.matches("[2-9*#]+")) return false;
        int runs = 1;
        for (int i = 1; i < code.length(); i++) if (code.charAt(i) != code.charAt(i - 1)) runs++;
        return runs * 3 <= code.length() * 2;
    }

    /** Not on the main thread. */
    private static void type(String code) {
        try {
            AdbShell.run("am start-foreground-service -n dev.local.macros/.WatchKeys -a dial --es digits '" + code + "' >/dev/null", 8000);
            Log.w(TAG, "a word for the text box");
        } catch (Exception e) { Log.w(TAG, "word: " + e); }
    }

    /** Reads which codes are plain ones. Runs when the app starts and after each shortcut. */
    static void refresh(Context c) {
        if (c == null) return;
        new Thread(() -> read(c), "codes").start();
    }
    private static void read(Context c) {
            try {
                String out = AdbShell.run("cd " + DIR + " && grep -H -E '^(number|" + NEEDS_CALL + ")=' *.meta; echo done", 8000);
                if (out.endsWith("done")) store(c).edit().putString("plain", String.join(",", plain(out)))
                        .putString("all", out.replaceAll("(?m)^.*[.]meta:number=([0-9]+)\\s*$", "$1,").replaceAll("(?m)^[^,]*$|\\s", "")).apply();
            } catch (Exception e) { Log.w(TAG, "codes: " + e); }
    }

    static java.util.Set<String> plain(String grep) {
        Map<String, String> number = new HashMap<>();
        java.util.Set<String> call = new java.util.HashSet<>(), out = new java.util.TreeSet<>();
        for (String line : grep.split("\\r?\\n")) {
            int colon = line.indexOf(".meta:"), eq = line.indexOf('=', colon);
            if (colon < 0 || eq < 0) continue;
            String name = line.substring(0, colon), key = line.substring(colon + 6, eq), value = line.substring(eq + 1).trim();
            if (key.equals("number")) number.put(name, value);
            else if (!value.isEmpty() && !value.equals("0")) call.add(name);
        }
        for (Map.Entry<String, String> e : number.entrySet())
            if (!call.contains(e.getKey()) && e.getValue().matches("[0-9]{1,8}")) out.add(e.getValue());
        // One code on two macros: only quick if neither needs the call.
        for (String name : call) if (number.get(name) != null) out.remove(number.get(name));
        return out;
    }

    private static SharedPreferences store(Context c) { return c.getSharedPreferences("codes", 0); }

    /** True if this dial was a plain shortcut and is being handled here. */
    static boolean handle(Redirect r, Uri uri) {
        long began = SystemClock.elapsedRealtime();
        Context c = r.getApplicationContext();
        if (uri == null || !"tel".equals(uri.getScheme())) return false;
        String code = uri.getSchemeSpecificPart(), built = Redirect.commandFor(uri, c.getApplicationInfo().sourceDir);
        boolean word = word(c, code) || fromWatch(code) && !quick(c, code) && unknown(c, code);
        if (!word && !quick(c, code)) return false;

        CountDownLatch told = hidden = new CountDownLatch(1);
        ShortcutStatus.accepted(code, began);
        // Audio calls can block for half a second while the phone switches to a call: never wait for them.
        java.util.concurrent.FutureTask<AudioManager> playing = new java.util.concurrent.FutureTask<>(() -> {
            AudioManager audio = c.getSystemService(AudioManager.class);
            return audio.isMusicActive() ? audio : null;
        });
        new Thread(playing, "music?").start();
        Dark.Session[] dark = {null};
        Thread screen = new Thread(() -> dark[0] = Dark.begin(c, !word && built == null), "dark?");
        screen.start();
        new Thread(() -> {
            // Give the call screen filter a moment to hear about it first; it asks within this time.
            try { told.await(350, TimeUnit.MILLISECONDS); } catch (InterruptedException ignored) {}
            r.cancelCall();
            Log.w(TAG, "quick: call ended after " + (SystemClock.elapsedRealtime() - began) + "ms, filter "
                    + (told.getCount() == 0));
            new Thread(() -> {
                try { if (playing.get() != null) resume(playing.get()); } catch (Exception e) { Log.w(TAG, "music: " + e); }
            }, "music").start();
            try { screen.join(3000); } catch (InterruptedException ignored) {}
            if (!word) { work(c, code, built, dark[0]); return; }
            type(code);
            if (dark[0] != null) dark[0].release();
        }, "quick").start();
        return true;
    }

    /** A shortcut that needs no call audio, and never an emergency number. */
    private static boolean quick(Context c, String code) {
        if (code == null || !code.matches("[0-9]{1,8}")) return false;
        if (Redirect.commandFor(Uri.fromParts("tel", code, null), "") == null) {
            boolean known = false;
            for (String p : store(c).getString("plain", "").split(",")) known |= p.equals(code);
            if (!known || code.equals("1") || code.equals("8") || code.startsWith("00")) { refresh(c); return false; }
        }
        try { return !emergency(c, code); }
        catch (RuntimeException e) { return false; }
    }

    // The phone itself knows only 112 and 911.
    private static final java.util.Set<String> EMERGENCY = java.util.Set.of("100", "101", "102", "108", "112", "911"),
            // India's other help lines: always real calls unless a shortcut or a text box has that number
            HELP = java.util.Set.of("103", "104", "109", "139", "181", "1033", "1070", "1073", "1077", "1078", "1090", "1091", "1096", "1098", "1099", "1930", "14416", "14567");
    private static boolean emergency(Context c, String code) {
        return EMERGENCY.contains(code) || c.getSystemService(TelephonyManager.class).isEmergencyNumber(code);
    }

    private static boolean listed(Context c, String code) { return java.util.Arrays.asList(store(c).getString("all", "").split(",")).contains(code); }

    /**
     * True for a short number from the watch that is nothing: no shortcut and no help line. It must not become a call,
     * since this phone's owner never calls a number under 10 digits except in an emergency.
     */
    private static boolean unknown(Context c, String code) {
        if (!code.matches("[0-9*#]{1,9}") || code.startsWith("00") || code.equals("1") || code.equals("8") || HELP.contains(code)
                || Redirect.commandFor(Uri.fromParts("tel", code, null), "") != null) return false;
        try {
            if (emergency(c, code)) return false;
            if (listed(c, code)) return false; // a shortcut that needs its call
            Thread look = new Thread(() -> read(c), "codes now"); // it may be newer than the list
            look.start();
            look.join(1500);
        } catch (Exception e) { return false; }
        return !listed(c, code);
    }
    private static volatile String asked = ""; // what the watch dialled last, in case the answer came too late and the call began
    private static volatile long askedAt = -100000;
    private static boolean fromWatch(String code) { return code != null && code.equals(asked) && SystemClock.elapsedRealtime() - askedAt < 6000; }

    /** Asked by the patched Bluetooth app (phone-fixes/dial-gate) before a watch dial becomes a call. */
    static Bundle gate(Context c, String method, String code) {
        if (Binder.getCallingUid() != android.os.Process.BLUETOOTH_UID || c == null || code == null) return null;
        long id = Binder.clearCallingIdentity();
        try {
            Bundle b = new Bundle();
            if ("quick".equals(method)) {
                asked = code;
                askedAt = SystemClock.elapsedRealtime();
                b.putBoolean("quick", word(c, code) || quick(c, code) || unknown(c, code) || quick(c, code)); // quick again: unknown reads the list anew
            }
            else if ("run".equals(method) && word(c, code)) type(code);
            else if ("run".equals(method) && quick(c, code)) {
                String built = Redirect.commandFor(Uri.fromParts("tel", code, null), c.getApplicationInfo().sourceDir);
                Log.w(TAG, "no-call shortcut");
                work(c, code, built, Dark.begin(c, built == null));
            } else if ("run".equals(method) && unknown(c, code)) { Log.w(TAG, "no such code"); type(code); } // shows a card
            else return null;
            return b;
        } finally { Binder.restoreCallingIdentity(id); }
    }

    private static void work(Context c, String code, String built, Dark.Session dark) {
        String msg;
        try {
            if (built != null) msg = AdbShell.run(built);
            else {
                String name = AdbShell.run(Redirect.lookup(code), 8000).trim().replaceAll("[^A-Za-z0-9_-]", "");
                msg = name.isEmpty() ? "Shortcut " + code + " is no longer set" : AdbShell.run(Redirect.runMacro(name), 300000);
            }
        } catch (Exception e) { msg = "Shortcut failed: " + e; }
        Log.w(TAG, "quick: " + msg);
        if (dark != null) dark.release();
        if (msg.contains("screenoff-pending")) {
            try { Thread.sleep(500); AdbShell.run("input keyevent KEYCODE_SLEEP"); } catch (Exception e) { Log.w(TAG, "screen off failed: " + e); }
        }
        String text = msg;
        if (!text.trim().isEmpty()) new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(c, text, Toast.LENGTH_SHORT).show());
        refresh(c);
    }

    /** Music normally carries on by itself once the call is gone. Press Play only if it did not. */
    private static void resume(AudioManager audio) {
        int quiet = 0;
        for (int i = 0; i < 30; i++) {
            SystemClock.sleep(150);
            if (audio.getMode() != AudioManager.MODE_NORMAL) { quiet = 0; continue; }
            if (audio.isMusicActive()) return;
            if (++quiet == 10) {
                for (int a : new int[]{KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP})
                    audio.dispatchMediaKeyEvent(new KeyEvent(a, KeyEvent.KEYCODE_MEDIA_PLAY));
                Log.w(TAG, "music resumed");
                return;
            }
        }
    }
}
