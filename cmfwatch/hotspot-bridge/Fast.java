package dev.local.hotspot;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.RemoteException;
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
    private static final int ASK = 1, DIAL = 2; // as in its KeypadLink
    private static volatile IBinder keypad;
    private static final Binder me = new Binder();

    /** True if this dial is a word. Tap Macros answers 1 with a box open, 2 for a minute after it closed. */
    private static boolean word(Context c, String code) {
        IBinder to = keypad;
        if (to == null || code == null || !code.matches("[0-9*#]{1,40}")) return false;
        Parcel ask = Parcel.obtain(), said = Parcel.obtain();
        try {
            if (!to.transact(ASK, ask, said, 0)) return false;
            int open = said.readInt();
            if (open == 0) return false;
            if (c.getSystemService(TelephonyManager.class).isEmergencyNumber(code)) return false;
            // Closed: only what is no shortcut of any kind and too short for somebody's number.
            return open == 1 || code.length() < 10 && !code.startsWith("00") && !code.equals("1") && !code.equals("8")
                    && Redirect.commandFor(Uri.fromParts("tel", code, null), "") == null
                    && !java.util.Arrays.asList(store(c).getString("all", code).split(",")).contains(code);
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, "keypad: " + e);
            return false;
        } finally { ask.recycle(); said.recycle(); }
    }

    private static void type(String code) {
        Parcel p = Parcel.obtain();
        try { p.writeString(code); keypad.transact(DIAL, p, null, IBinder.FLAG_ONEWAY); Log.w(TAG, "a word for the open text box"); }
        catch (RemoteException | RuntimeException e) { Log.w(TAG, "keypad: " + e); }
        finally { p.recycle(); }
    }

    /** Reads which codes are plain ones. Runs when the app starts and after each shortcut. */
    static void refresh(Context c) {
        if (c == null) return;
        new Thread(() -> {
            try {
                String out = AdbShell.run("cd " + DIR + " && grep -H -E '^(number|" + NEEDS_CALL + ")=' *.meta; stat -c 'uid %u' /data/data/dev.local.macros; echo done", 8000);
                java.util.regex.Matcher uid = java.util.regex.Pattern.compile("(?m)^uid ([0-9]{5,9})\\s*$").matcher(out);
                if (uid.find()) store(c).edit().putInt("macros", Integer.parseInt(uid.group(1))).apply();
                if (out.endsWith("done")) store(c).edit().putString("plain", String.join(",", plain(out)))
                        .putString("all", out.replaceAll("(?m)^.*[.]meta:number=([0-9]+)\\s*$", "$1,").replaceAll("(?m)^[^,]*$|\\s", "")).apply();
            } catch (Exception e) { Log.w(TAG, "codes: " + e); }
        }, "codes").start();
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
        boolean word = word(c, code);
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
        try { return !c.getSystemService(TelephonyManager.class).isEmergencyNumber(code); }
        catch (RuntimeException e) { return false; }
    }

    /** Asked by the patched Bluetooth app (phone-fixes/dial-gate) before a watch dial becomes a call. */
    static Bundle gate(Context c, String method, String code, Bundle more) {
        if (c != null && "keypad".equals(method) && more != null) {
            // Its uid was read as root. Asking Android fails: Tap Macros is hidden from this app.
            if (Binder.getCallingUid() != store(c).getInt("macros", -1)) { refresh(c); return null; }
            keypad = more.getBinder("to");
            Bundle b = new Bundle();
            b.putBinder("me", me);
            Log.w(TAG, "keyboard connected");
            return b;
        }
        if (Binder.getCallingUid() != android.os.Process.BLUETOOTH_UID || c == null || code == null) return null;
        long id = Binder.clearCallingIdentity();
        try {
            Bundle b = new Bundle();
            if ("quick".equals(method)) b.putBoolean("quick", word(c, code) || quick(c, code));
            else if ("run".equals(method) && word(c, code)) type(code);
            else if ("run".equals(method) && quick(c, code)) {
                String built = Redirect.commandFor(Uri.fromParts("tel", code, null), c.getApplicationInfo().sourceDir);
                Log.w(TAG, "no-call shortcut");
                work(c, code, built, Dark.begin(c, built == null));
            } else return null;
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
