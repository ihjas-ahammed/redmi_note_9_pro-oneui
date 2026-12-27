package dev.local.macros;

import android.content.Context;
import android.os.*;
import android.util.Log;

/**
 * Letter dial, for a macro with letter=1 (no code since 77 became the photo). With the Dial watchface on, the crown turns a
 * ring of letters like an old phone's dial, a click keeps the letter at the top, up to six. A quick double click takes the last one back. WatchLink does the moving. No notification, which would
 * cover the face.
 */
final class LetterMode implements WatchMode, LinkClient.Listener {
    private static final long IDLE = 15 * 60000L;
    private final LinkClient link;
    private final Runnable end;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final PowerManager.WakeLock awake;
    private int at; // letters turned, not wrapped, so the dial goes on round
    private int word, before; // packed as in WatchLink; before: as it was when the latest quick clicks began

    LetterMode(Context c, Runnable end) {
        this.end = end;
        awake = c.getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tapmacros:letter");
        awake.setReferenceCounted(false);
        touched();
        link = new LinkClient(c, this);
    }

    private void touched() {
        main.removeCallbacks(end);
        main.postDelayed(end, IDLE);
        awake.acquire(IDLE + 5000);
    }
    private void show() { link.send(WatchLink.SET, at, word, null); }

    static int add(int word, int at) {
        int n = WatchLink.length(word);
        return n == WatchLink.WORD ? word : word | Math.floorMod(at, WatchLink.LETTERS) + 1 << 5 * n;
    }
    static int drop(int word) {
        int n = WatchLink.length(word);
        return n == 0 ? 0 : word & (1 << 5 * (n - 1)) - 1;
    }

    @Override public void ready() { link.send(WatchLink.FACES); /* for the log */ link.send(WatchLink.HELLO); show(); }
    @Override public void failed(String why) { Log.w("LetterMode", why); main.post(end); }
    @Override public void text(String s) { Log.w("LetterMode", s); if (s.startsWith("failed")) main.post(end); }

    @Override public void turn(int steps) {
        touched();
        at += steps;
        show();
    }
    @Override public void click(int count) {
        touched();
        if (count == 1) { before = word; word = add(word, at); }
        else word = count == 2 ? drop(before) : drop(word);
        show();
    }
    @Override public void notDouble() { word = before; }
    @Override public boolean hold() { return true; }

    @Override public void close(boolean again) {
        main.removeCallbacksAndMessages(null);
        link.close();
        awake.release();
    }
}
