package dev.local.macros;

import android.content.*;
import android.os.*;
import android.util.Log;
import java.io.*;
import java.nio.file.*;

/**
 * The watchface with the keypad on it (faces/keypad): shown while text is dialled, then the face from before comes back.
 * It stays on the watch, so this only switches. It is sent again only when the watch has lost it, which a restart of the
 * watch does, and only to a free place. Main thread only.
 */
final class KeypadFace implements LinkClient.Listener {
    private static final int CLOSED = 700; // a box that closes and opens again at once does not switch twice
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static KeypadFace current;
    private static boolean want;
    private static int missed; // tries to go back that got no answer
    private static Context c;
    private static final Runnable go = KeypadFace::go;

    private final boolean show = want;
    private final LinkClient link;
    private boolean sending;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("keypadFace", Context.MODE_PRIVATE); }

    /** The keypad should be on the watch, or not. */
    static void want(Context from, boolean yes) {
        c = from.getApplicationContext();
        // Not wanted, but still marked as shown: this app was stopped in between.
        if (yes == want && (yes || current != null || missed > 2 || main.hasCallbacks(go) || !prefs(c).contains("before"))) return;
        if (yes) missed = 0;
        want = yes;
        main.removeCallbacks(go);
        main.postDelayed(go, yes ? 0 : CLOSED);
    }

    private static void go() {
        if (current != null) return; // looks again when that is done
        SharedPreferences p = prefs(c);
        if (want == p.contains("before")) return;
        current = new KeypadFace();
    }

    private KeypadFace() { link = new LinkClient(c, this); }

    @Override public void ready() {
        int id = prefs(c).getInt("id", 0);
        if (show) link.send(WatchLink.SHOW, id, 0, null);
        else link.send(WatchLink.SHOW, prefs(c).getInt("before", 0), id, null);
    }

    @Override public void text(String s) {
        String[] a = s.split(" ");
        if (sending) {
            sending = false;
            if (a[0].equals("ok")) {
                prefs(c).edit().putInt("id", Integer.parseInt(a[1])).commit();
                link.send(WatchLink.SHOW, Integer.parseInt(a[1]), 0, null);
            } else { prefs(c).edit().remove("before").commit(); done(s); }
        } else if (show && a[0].equals("ok")) {
            before(a[1].equals(a[2]) ? prefs(c).getInt("last", 0) : Integer.parseInt(a[2]));
            done(s);
        } else if (show && a[0].equals("gone")) {
            before(Integer.parseInt(a[1]));
            sending = true;
            send();
        } else {
            if (!show) prefs(c).edit().remove("before").commit();
            done(s);
        }
    }
    /** Kept apart as last, for when the watch already shows the keypad and does not say what was there. */
    private static void before(int id) { prefs(c).edit().putInt("before", id).putInt("last", id).commit(); }

    @Override public void failed(String why) { missed++; done("failed: " + why); }

    private void send() {
        new Thread(() -> { // reCMF may not read our files
            String to = "/data/data/dev.recmf.debug/cache/keypad.bin";
            try (InputStream in = c.getResources().openRawResource(c.getResources().getIdentifier("keypad", "raw", c.getPackageName()))) {
                File f = new File(c.getFilesDir(), "keypad.bin");
                Files.copy(in, f.toPath(), StandardCopyOption.REPLACE_EXISTING);
                AdbShell.run("cp '" + f + "' " + to + " && chown $(stat -c %U:%G /data/data/dev.recmf.debug/cache) " + to);
            } catch (Exception e) { Log.w("KeypadFace", e); }
            main.post(() -> link.send(WatchLink.ADD, 0, 0, to));
        }).start();
    }

    private void done(String s) {
        Log.w("KeypadFace", (show ? "keypad: " : "back: ") + s);
        link.leave();
        current = null;
        if (want != show) go();
    }
}
