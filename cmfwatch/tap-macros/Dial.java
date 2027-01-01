package dev.local.macros;

import ai.meta.miles.api.MilesApi;
import android.content.Context;
import android.os.SystemClock;
import android.util.Log;

/**
 * Turns the Dial watchface (faces/dial) through Miles, by sending today's weather with made-up numbers, which place the
 * letters. The dial glides after the crown; at the end it goes back to A and Miles sends the real weather again.
 */
final class Dial implements MilesApi.WatchListener {
    static final int LETTERS = 26, STEPS = 3, WORD = 6; // as in faces/dial/make_assets.py
    private static final long FRAME = 60; // ms. The watch froze on 28 with a heavier face
    private static final double PULL = 15; // how firmly the dial follows the crown, per second

    interface Ended { void ended(String why); }

    private final Context c;
    private final Ended ended;
    private final Object lock = new Object();
    private boolean on = true, lost; // lost: Miles has ended it
    private int want; // letters turned since the start, not wrapped
    private int word; // the letters kept, 5 bits each, first one lowest

    Dial(Context c, Ended ended) {
        this.c = c.getApplicationContext();
        this.ended = ended;
        new Thread(this::run, "dial").start();
    }

    void set(int at, int letters) { synchronized (lock) { want = at; word = letters; lock.notifyAll(); } }
    void close() { synchronized (lock) { on = false; lock.notifyAll(); } }

    @Override public void onStarted() {}
    @Override public void onKey(int code) {}
    @Override public void onEnded(String why) {
        boolean early;
        synchronized (lock) { early = on; lost = true; on = false; lock.notifyAll(); }
        if (early) ended.ended(why);
    }

    /** The step nearest to a dial position, counted from the start and not wrapped. */
    static int step(double pos) { return (int) Math.round(pos * STEPS); }

    /** Letter n of a packed word: 0 for none, 1 to 26. */
    static int letter(int word, int n) { return word >> 5 * n & 31; }
    static int length(int word) { int n = 0; while (n < WORD && letter(word, n) != 0) n++; return n; }

    /** Puts a dial position and word into the weather, as faces/dial/make_assets.py lists it. The letter at the top is shown after the word. */
    static void fill(byte[] p, int step, int word) {
        int top = Math.floorMod(Math.floorDiv(step, STEPS), LETTERS), n = length(word);
        int near = Math.floorMod(Math.floorDiv(2 * step + STEPS, 2 * STEPS), LETTERS);
        if (n < WORD) word |= near + 1 << 5 * n;
        p[0] = (byte) (54 + letter(word, 0));
        p[1] = (byte) (100 + 52 + LETTERS * Math.floorMod(step, STEPS) + top);
        p[2] = (byte) (100 + letter(word, 2));
        p[3] = (byte) (100 + letter(word, 3));
        int air = letter(word, 4);
        while (air % 28 != letter(word, 5)) air += 27; // one number for two letters
        p[5] = (byte) (air >> 8);
        p[6] = (byte) air;
        p[7] = (byte) letter(word, 1);
    }

    private void run() {
        MilesApi.WatchSession dial = null;
        try {
            dial = MilesApi.watchDial(c, this);
            byte[] p = dial.base.clone();
            double at = 0, speed = 0;
            int shown = Integer.MIN_VALUE, written = -1, kept;
            boolean resting = false, leaving = false; // resting: the last thing sent was a rest
            long last = 0;
            while (true) {
                int goal;
                synchronized (lock) {
                    while (on && resting && want == at && word == written) lock.wait();
                    if (lost) return;
                    if (!on && !leaving) { leaving = true; word = 0; want = (int) Math.round(at / LETTERS) * LETTERS; } // back to A, then stop
                    goal = want;
                    kept = word;
                }
                if (leaving && resting && at == goal && kept == written) break;
                long now = SystemClock.elapsedRealtime();
                if (resting || last == 0) last = now - FRAME;
                double dt = Math.min(0.1, (now - last) / 1000.0), off = at - goal, push = (speed + PULL * off) * dt, fade = Math.exp(-PULL * dt);
                last = now;
                at = goal + (off + push) * fade;
                speed = (speed - PULL * push) * fade;
                resting = Math.abs(at - goal) < 0.012 && Math.abs(speed) < 0.15;
                if (resting) { at = goal; speed = 0; }
                int next = step(at);
                if (next != shown || kept != written) {
                    fill(p, next, kept);
                    dial.show(p.clone());
                    shown = next;
                    written = kept;
                }
                long wait = last + FRAME - SystemClock.elapsedRealtime();
                if (wait > 0) Thread.sleep(wait);
            }
        } catch (Exception e) {
            Log.w("Dial", e.toString());
            boolean early;
            synchronized (lock) { early = on; on = false; }
            if (early) ended.ended(String.valueOf(e.getMessage()));
        } finally {
            if (dial != null) dial.close();
        }
    }
}
