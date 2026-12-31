package dev.local.macros;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.util.Log;

/**
 * While a watch mode is on, Call Toggles asks here whether a number dialled on the watch is a word for an open text box.
 * It holds this binder; nothing else may use it. Emergency numbers never get here.
 */
final class KeypadLink extends Binder {
    static final int ASK = 1, DIAL = 2; // also in Call Toggles' Fast.java
    private static final Uri TOGGLES = Uri.parse("content://dev.local.hotspot.shortcuts");
    private static final long AFTER = 60000; // a word dialled just after the box closed must not become a call
    private static KeypadLink active;

    private final Context c;
    private final String channel;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final java.util.function.Supplier<WatchMode> mode;
    private final Runnable end = this::end;
    private volatile boolean ended;
    private ContentProviderClient held; // open for as long as we are, so Android keeps Call Toggles running

    static boolean on(Context c) { return c.getSharedPreferences("typing", 0).getBoolean("keypad", true); }
    static void on(Context c, boolean yes) { c.getSharedPreferences("typing", 0).edit().putBoolean("keypad", yes).apply(); }

    /** Main thread. Call when a mode starts. */
    static void start(Context c, String channel, java.util.function.Supplier<WatchMode> mode) {
        Context app = c.getApplicationContext();
        Speller.keypad = on(c) ? digits -> Typing.words(app).keypad(digits) : null;
        if (active != null) active.end();
        if (Speller.keypad == null) return;
        active = new KeypadLink(app, channel, mode);
        active.connect();
    }

    /** Main thread. The mode is over; stays a minute for a word still on its way. */
    static void stop() { if (active != null) { active.main.removeCallbacks(active.end); active.main.postDelayed(active.end, AFTER); } }

    private KeypadLink(Context c, String channel, java.util.function.Supplier<WatchMode> mode) {
        this.c = c;
        this.channel = channel;
        this.mode = mode;
    }

    private void connect() {
        new Thread(() -> {
            synchronized (this) {
                if (ended) return;
                try {
                    if (held != null) held.close();
                    held = c.getContentResolver().acquireUnstableContentProviderClient(TOGGLES);
                    Bundle b = new Bundle();
                    b.putBinder("to", this);
                    Bundle got = held == null ? null : held.call("keypad", null, b);
                    IBinder there = got == null ? null : got.getBinder("me");
                    if (there == null) throw new IllegalStateException("Call Toggles is missing or too old");
                    there.linkToDeath(() -> main.postDelayed(() -> { if (!ended) connect(); }, 300), 0);
                } catch (Exception e) {
                    Log.w("Keypad", e.toString());
                    main.postDelayed(() -> { if (!ended) connect(); }, 5000);
                }
            }
        }, "keypad").start();
    }

    private void end() {
        ended = true;
        main.removeCallbacksAndMessages(null);
        if (active == this) active = null;
        new Thread(() -> { synchronized (this) { if (held != null) held.close(); held = null; } }, "keypad").start();
    }

    @Override protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        if (code != ASK && code != DIAL) return super.onTransact(code, data, reply, flags);
        try { if (Binder.getCallingUid() != c.getPackageManager().getPackageUid("dev.local.hotspot", 0)) return false; }
        catch (android.content.pm.PackageManager.NameNotFoundException e) { return false; }
        if (code == DIAL) {
            String digits = data.readString();
            if (digits != null && digits.matches("[0-9*#]{1,40}")) main.post(() -> dial(digits));
            return true;
        }
        WatchMode m = mode.get();
        boolean open = !ended && m != null && m.typing();
        reply.writeInt(ended ? 0 : open ? 1 : Speller.idle() < AFTER ? 2 : 0);
        return true;
    }

    private void dial(String digits) {
        WatchMode m = mode.get();
        if (m != null && m.typing()) { m.dial(digits); return; }
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.cancel(51);
        nm.notify(51, new Notification.Builder(c, channel).setSmallIcon(android.R.drawable.stat_sys_data_bluetooth).setTimeoutAfter(10000)
                .setContentTitle("Keyboard is closed").setContentText("Nothing was typed or called. Open a text box first.").build());
    }
}
