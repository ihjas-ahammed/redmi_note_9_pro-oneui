package dev.local.macros;

import ai.meta.miles.api.MilesApi;
import android.content.Context;
import android.media.AudioManager;
import android.os.*;
import android.util.Log;

/** A water reminder, or dial 664: turn sets the glasses, holding the crown adds them in Miles. It ends by itself, so that the crown is soon the watch's own again.
 *  A reminder that nobody answered (saved, or left with 2 clicks) comes again. */
final class WaterMode implements WatchMode {
    private static final long CONNECT = 25000, FIRST = 2 * 60000L, AFTER_KEY = 45000;
    private final Context c;
    private final String channel;
    private final Runnable end;
    private final boolean due; // a reminder, not dialled
    private final int times; // its cards before this one
    private int had; // glasses in Miles at its first card, -1 when not known
    private long shown;
    private final Water water = new Water();
    private final PowerManager.WakeLock awake;
    private final AudioManager audio;
    private final Handler main = new Handler(Looper.getMainLooper());
    private WatchCard card;
    private boolean ready, asked, closed, done;

    /** opened: "due", the cards so far and the glasses at the first one; null when it was dialled. */
    WaterMode(Context c, String channel, String opened, Runnable end) {
        this.c = c;
        this.channel = channel;
        String[] w = opened == null ? new String[0] : opened.split(" ");
        due = w.length == 3;
        times = due ? Integer.parseInt(w[1]) : 0;
        had = due ? Integer.parseInt(w[2]) : -1;
        this.end = end;
        audio = c.getSystemService(AudioManager.class);
        awake = c.getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tapmacros:water");
        awake.setReferenceCounted(false);
        endIn(CONNECT);
        new Thread(() -> {
            int n = -1;
            try {
                MilesApi.Result r = MilesApi.run(c, "health", "show");
                if (r.ok()) n = r.object().optInt("water_glasses", -1);
            } catch (Exception e) { Log.w("WaterMode", "no count"); }
            int today = n;
            main.post(() -> {
                if (closed) return;
                if (due && card == null && had >= 0 && today > had) { done = true; end.run(); return; } // added in Miles meanwhile
                if (had < 0) had = today;
                water.today(today);
                asked = true;
                first();
            });
        }, "water").start();
        main.postDelayed(() -> { asked = true; first(); }, 4000);
    }

    private void endIn(long ms) {
        main.removeCallbacks(over);
        main.postDelayed(over, ms);
        awake.acquire(ms + 5000);
    }
    private final Runnable over = this::over;
    private void over() { if (!closed) end.run(); }

    /** The keys of the watch arrive: only now a card makes sense. */
    @Override public void ready() {
        if (ready || closed) return;
        ready = true;
        endIn(FIRST);
        first();
    }
    private void first() {
        if (!ready || !asked || closed || card != null) return;
        shown = System.currentTimeMillis();
        card = new WatchCard(c, channel, water.title(), water.text());
    }

    /** False during a phone call, before the first card, and once it is saved. */
    private boolean mine() {
        int m = audio.getMode();
        if (closed || done || card == null || water.saving() || m == AudioManager.MODE_RINGTONE || m == AudioManager.MODE_IN_CALL) return false;
        endIn(AFTER_KEY);
        return true;
    }
    private void show(boolean now) { card.show(water.title(), water.text(), now); }

    @Override public void turn(int steps) { if (mine()) { main.removeCallbacks(leave); water.turn(steps); show(false); } }

    @Override public void click(int count) {
        if (!mine()) return;
        if (count == 2) main.postDelayed(leave, 700); // unless it turns into a hold
        else show(true); // a click closes the card on the watch
    }

    private final Runnable leave = () -> { if (!closed && !done && !water.saving()) bye("Water", "Not saved. Dial 664 to add it later"); };
    @Override public void notDouble() { main.removeCallbacks(leave); }

    @Override public boolean hold() {
        main.removeCallbacks(leave);
        if (!mine()) return false;
        int n = water.save();
        if (n == 0) { bye("Water", "Nothing to save"); return false; }
        endIn(60000);
        new Thread(() -> {
            int total = -1;
            String no = null, step = null;
            boolean unsure = false;
            try {
                MilesApi.Result r = MilesApi.run(c, "health", "water", "+" + n);
                if (r.ok()) {
                    total = r.object().optInt("water_glasses", -1);
                    step = r.object().optString("checked", null); // the step of the task linked to water in Miles
                } else no = r.error();
            } catch (Exception e) { unsure = true; }
            int now = total;
            String why = no, checked = step;
            boolean open = unsure;
            main.post(() -> answered(n, now, checked, why, open));
        }, "water").start();
        return false; // the answer ends it
    }

    private void answered(int n, int total, String checked, String why, boolean unsure) {
        if (closed) return;
        if (unsure) bye("Not sure it is saved", "Look in Miles before you add it again");
        else if (why == null) bye("Saved: " + Water.count(n), Water.saved(total, checked));
        else {
            Log.w("WaterMode", "not saved");
            water.failed();
            endIn(AFTER_KEY);
            card.show("Not saved", why.startsWith("no access") ? "Tap Connect Miles in Tap Macros, under Keys" : "Hold to try again", true);
        }
    }

    private void bye(String title, String text) {
        done = true;
        WaterAlarm.done(c);
        card.close(title, text);
        main.removeCallbacks(over);
        main.postDelayed(over, 300);
    }

    @Override public void close(boolean again) {
        if (!closed && due && !done) {
            if (card == null) WaterAlarm.again(c, times, had); // the watch is away
            else WaterAlarm.unanswered(c, shown, times + 1, had);
        }
        closed = true;
        main.removeCallbacksAndMessages(null);
        if (awake.isHeld()) awake.release();
    }
}
