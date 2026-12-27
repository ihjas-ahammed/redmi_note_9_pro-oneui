package dev.local.macros;

import android.content.Context;
import android.os.*;
import android.util.Log;
import dev.local.watchrecorder.LocalLink;
import java.io.File;

/**
 * A call to the watch that Tap Macros places itself, so nothing is dialled. While it lasts the watch is the phone's
 * microphone. Ending it on the watch is told apart from losing the link.
 */
final class WatchCall {
    interface Events { void ready(); void ended(boolean hungUp, boolean wasReady); }

    private final Handler main = new Handler(Looper.getMainLooper());
    private final String token = "macro-rec-" + java.util.UUID.randomUUID();
    private final File flag, hangup;
    private final Events events;
    private final long started = SystemClock.elapsedRealtime();
    private final Runnable watch = this::look;
    private long touched;
    private boolean ready, over;

    WatchCall(Context c, Events events) throws java.io.IOException {
        this.events = events;
        flag = new File(c.getFilesDir(), token);
        hangup = new File(flag + ".hangup");
        LocalLink.call(c, token);
        main.postDelayed(watch, 100);
    }

    private void look() {
        if (over) return;
        long now = SystemClock.elapsedRealtime();
        if (hangup.exists()) { over(true); return; }
        if (flag.exists()) {
            if (now - touched > 4000) { touched = now; flag.setLastModified(System.currentTimeMillis()); }
            if (!ready) { ready = true; Log.w("WatchCall", "ready after " + (now - started) + "ms"); events.ready(); }
        } else if (ready || now - started > 8000) { over(false); return; }
        if (!over) main.postDelayed(watch, 150);
    }

    private void over(boolean hungUp) {
        stop();
        Log.w("WatchCall", "ended, hung up " + hungUp);
        events.ended(hungUp, ready);
    }

    /** The crown's own way to end it. */
    void hangUp() { if (!over) over(true); }

    /** Ends the call without telling anyone. */
    void stop() {
        over = true;
        main.removeCallbacks(watch);
        LocalLink.stop(token);
        hangup.delete();
        flag.delete();
    }
}
