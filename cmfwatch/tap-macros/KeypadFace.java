package dev.local.macros;

import ai.meta.miles.api.MilesApi;
import android.content.*;
import android.os.*;
import android.util.Log;
import java.io.*;
import java.nio.file.*;
import org.json.JSONObject;

/**
 * The watchface with the keypad on it (faces/keypad): shown while text is dialled, then the face from before comes back.
 * It stays on the watch, so this only switches. It is sent again only when the watch has lost it, which a restart of the
 * watch does, and only to a free place. Main thread only.
 */
final class KeypadFace {
    private static final int CLOSED = 700; // a box that closes and opens again at once does not switch twice
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static KeypadFace current;
    private static boolean want;
    private static int missed; // tries to go back that got no answer
    private static Context c;
    private static final Runnable go = KeypadFace::go;

    private final boolean show = want;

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

    private KeypadFace() { new Thread(this::work, "keypad face").start(); }

    private void work() {
        SharedPreferences p = prefs(c);
        int id = p.getInt("id", 0);
        String said;
        try {
            if (show) {
                JSONObject r = MilesApi.watch(c, "face_show", null, "id", "" + id);
                // Kept apart as last, for when the watch already shows the keypad and does not say what was there.
                int before = r.getInt("before");
                if (!r.optBoolean("gone") && before == id) before = p.getInt("last", 0);
                p.edit().putInt("before", before).putInt("last", before).commit();
                if (r.optBoolean("gone")) {
                    id = MilesApi.watch(c, "face_add", file()).getInt("id");
                    p.edit().putInt("id", id).commit();
                    MilesApi.watch(c, "face_show", null, "id", "" + id);
                }
            } else {
                MilesApi.watch(c, "face_show", null, "id", "" + p.getInt("before", 0), "from", "" + id);
                p.edit().remove("before").commit();
            }
            said = "ok";
        } catch (Exception e) {
            said = "failed: " + e.getMessage();
            if (show) p.edit().remove("before").commit();
        }
        String s = said;
        main.post(() -> done(s));
    }

    private File file() throws IOException {
        File f = new File(c.getFilesDir(), "keypad.bin");
        try (InputStream in = c.getResources().openRawResource(c.getResources().getIdentifier("keypad", "raw", c.getPackageName()))) {
            Files.copy(in, f.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        return f;
    }

    private void done(String s) {
        Log.w("KeypadFace", (show ? "keypad: " : "back: ") + s);
        if (!s.equals("ok")) missed++;
        current = null;
        if (want != show) go();
    }
}
