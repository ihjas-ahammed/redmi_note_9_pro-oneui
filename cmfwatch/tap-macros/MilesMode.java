package dev.local.macros;

import ai.meta.miles.api.MilesApi;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.*;
import android.util.Log;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONObject;

/** Dial 11: Miles on the watch. MilesMenu holds the screens; this shows them and runs the commands through the Miles API. The phone's screen is not needed. */
final class MilesMode implements WatchMode, MilesMenu.Host {
    private static final long IDLE = 15 * 60000L;
    private final Context c;
    private final WatchCard card;
    private final Crown crown;
    private final Runnable end;
    private final PowerManager.WakeLock awake;
    private final AudioManager audio;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Runnable single = this::single;
    private final MilesMenu menu;
    private boolean closed, waits, left, skip; // waits: a click that may still become a double one
    private volatile int asked;

    MilesMode(Context c, String channel, Crown crown, Runnable end) {
        this.c = c;
        this.crown = crown;
        this.end = end;
        audio = c.getSystemService(AudioManager.class);
        awake = c.getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tapmacros:miles");
        awake.setReferenceCounted(false);
        card = new WatchCard(c, channel, "Miles ON", "Turn to pick · click opens · 2 clicks: back · hold exits");
        touched();
        new Thread(() -> Typing.prepare(c), "words").start();
        menu = new MilesMenu(this);
    }

    private void touched() {
        main.removeCallbacks(end);
        main.postDelayed(end, IDLE);
        awake.acquire(IDLE + 5000);
    }

    /** During a phone call the crown is the watch's own. */
    private boolean resting() {
        int m = audio.getMode();
        touched();
        return closed || m == AudioManager.MODE_RINGTONE || m == AudioManager.MODE_IN_CALL;
    }

    // ---- the crown

    @Override public void turn(int steps) {
        if (resting()) return;
        if (waits) { single(); return; } // pressed a little while turning: the click counts, for what you saw
        menu.turn(steps);
    }

    @Override public boolean typing() { return menu.typing(); }
    @Override public void dial(String digits) { touched(); menu.dial(digits); }

    @Override public void click(int count) {
        if (resting()) return;
        left = skip = false;
        if (count == 1) {
            if (menu.typing()) { menu.click(); return; }
            waits = true;
            main.postDelayed(single, crown.settles(SystemClock.elapsedRealtime()));
        } else if (count == 2) {
            drop();
            left = menu.twice();
        }
    }

    private void single() { drop(); menu.click(); }
    private void drop() { waits = false; main.removeCallbacks(single); }

    @Override public void notDouble() {
        if (left) skip = true; // it already went back one screen
        else menu.notTwice();
        left = false;
    }

    @Override public boolean hold() {
        drop();
        if (resting()) return true;
        if (skip) { skip = false; return false; }
        return menu.hold();
    }

    // ---- for the menu

    @Override public void card(String title, String text, boolean now) { card.show(title, text, now); }
    @Override public Speller.Guess words() { return Typing.words(c)::order; }
    @Override public void typed(String text) { Typing.sent(c, text); }
    @Override public long now() { return SystemClock.elapsedRealtime(); }

    private SharedPreferences store() { return c.getSharedPreferences("milesPicks", 0); }
    @Override public List<String> recent(String list) { return Arrays.asList(store().getString(list, "").split("\n")); }
    @Override public void picked(String list, String name) {
        List<String> all = new ArrayList<>(recent(list));
        all.remove(name);
        all.add(0, name);
        store().edit().putString(list, String.join("\n", all.subList(0, Math.min(8, all.size())))).apply();
    }

    @Override public void ask(String... command) {
        int id = ++asked;
        main.postDelayed(() -> { if (!closed && id == asked && menu.blank()) card.show("Miles", "One moment", true); }, 900);
        io.execute(() -> {
            JSONObject answer = null;
            String why = null;
            boolean unsure = false;
            try {
                MilesApi.Result r = MilesApi.run(c, command);
                if (r.ok()) answer = r.json(); else why = r.error();
            } catch (Exception e) { why = e.getMessage(); unsure = true; }
            if (why != null) Log.w("MilesMode", command[0] + " " + command[1] + " failed" + (unsure ? ", no answer" : "")); // no names or amounts
            JSONObject got = answer;
            String said = why != null && why.startsWith("no access") ? "Tap Connect Miles in Tap Macros, under Keys" : why;
            boolean open = unsure;
            main.post(() -> {
                if (closed || id != asked || !menu.waiting()) return;
                if (got != null) menu.answered(got); else menu.failed(String.valueOf(said), open);
            });
        });
    }

    @Override public void close(boolean again) {
        closed = true;
        main.removeCallbacksAndMessages(null);
        card.close("Miles OFF", WatchCard.bye(again));
        io.shutdown(); // a change on its way is still finished
        if (awake.isHeld()) awake.release();
    }
}
