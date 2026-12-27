package dev.local.macros;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.os.*;

/** The one notification a watch mode shows, paced so Bluetooth keeps up with a fast spin. Main thread only. */
final class WatchCard {
    static final int ID = 50;
    private static final long GAP = 450;
    private final Context c;
    private final String channel;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final long started = SystemClock.elapsedRealtime();
    private final Runnable show = this::showNow;
    private String title, text;
    private long shownAt;
    private boolean closed, quiet;

    WatchCard(Context c, String channel, String title, String text) {
        this.c = c;
        Lines.load(c);
        this.channel = channel;
        post(title, text);
    }

    /** The first turn shows at once. During a spin the watch gets a steady few per second, then the final item. */
    void show(String title, String text, boolean now) {
        if (closed || quiet) return;
        this.title = title;
        this.text = text;
        long time = SystemClock.elapsedRealtime(), wait = now ? 0 : Math.max(0, shownAt + GAP - time);
        if (time - started < 1200) wait = Math.max(wait, started + 1200 - time); // let the first card be seen
        main.removeCallbacks(show);
        main.postDelayed(show, wait);
    }

    /** This one, then none until awake(): each notification takes over the watch's screen. */
    void last(String title, String text) {
        quiet = false;
        show(title, text, true);
        quiet = true;
    }
    void awake() { quiet = false; }

    private void showNow() {
        shownAt = SystemClock.elapsedRealtime();
        post(title, text);
    }

    // Short and not ongoing, so reCMF passes it to the watch.
    private void post(String title, String text) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        title = Lines.fitTitle(title);
        text = Lines.fit(text); // three lines are all the watch shows
        nm.cancel(ID);
        nm.notify(ID, new Notification.Builder(c, channel).setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setContentTitle(title).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text))
                .setTimeoutAfter(20000).build());
    }

    static String bye(boolean again) { return again ? "Hold again within 5 seconds to turn it back on" : "Back to normal"; }

    void close(String title, String text) {
        main.removeCallbacks(show);
        post(title, text);
        closed = true;
    }
}
