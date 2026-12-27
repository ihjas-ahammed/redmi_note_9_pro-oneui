package dev.local.macros;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.InputStream;

/** The word list, loaded once. Words you send are kept only in this app's private storage. */
final class Typing {
    private static Words words;

    static synchronized Words words(Context c) {
        if (words == null) {
            int id = c.getResources().getIdentifier("words", "raw", c.getPackageName());
            try (InputStream in = c.getResources().openRawResource(id)) {
                words = new Words(in, store(c).getString("mine", ""));
                words.gboard(store(c).getString("gboard", ""));
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        }
        return words;
    }

    /** Loads the list, then takes Gboard's learned words again if the last copy is a day old. Not on the main thread. */
    static void prepare(Context c) {
        words(c);
        long now = System.currentTimeMillis();
        if (Math.abs(now - store(c).getLong("gboardAt", 0)) < 24 * 3600000L) return;
        try {
            String out = AdbShell.run("CLASSPATH=" + c.getPackageCodePath() + " app_process /system/bin dev.local.macros.Root gboard 2>/dev/null");
            int from = out.indexOf("words:"), to = out.indexOf(":end");
            if (from < 0 || to < from) return;
            String list = out.substring(from + 6, to).trim();
            store(c).edit().putString("gboard", list).putLong("gboardAt", now).apply();
            synchronized (Typing.class) { words.gboard(list); }
        } catch (Exception e) { android.util.Log.w("Typing", "Gboard words: " + e); }
    }

    static void sent(Context c, String text) {
        Words w = words(c);
        w.learn(text);
        store(c).edit().putString("mine", w.saved()).apply();
    }

    private static SharedPreferences store(Context c) { return c.getSharedPreferences("typing", 0); }
}
