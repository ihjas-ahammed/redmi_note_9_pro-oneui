package dev.local.macros;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.*;
import android.media.AudioManager;
import android.util.Log;
import java.util.TimeZone;

/** Starts the water reminders on time and always sets the next one. Also after a restart, an update, and when the clock is changed. */
public final class WaterAlarm extends BroadcastReceiver {
    private static final String DUE = "dev.local.macros.WATER";

    static boolean on(Context c) { return c.getSharedPreferences("water", 0).getBoolean("on", true); }
    static void on(Context c, boolean on) {
        c.getSharedPreferences("water", 0).edit().putBoolean("on", on).apply();
        set(c, Water.next(System.currentTimeMillis(), TimeZone.getDefault()), on);
    }
    static void again(Context c) { set(c, Water.later(System.currentTimeMillis(), TimeZone.getDefault()), on(c)); }

    private static void set(Context c, long at, boolean on) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent p = PendingIntent.getBroadcast(c, 51, new Intent(c, WaterAlarm.class).setAction(DUE), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        if (on) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p); else am.cancel(p);
    }

    @Override public void onReceive(Context c, Intent i) {
        String action = String.valueOf(i.getAction());
        set(c, Water.next(System.currentTimeMillis(), TimeZone.getDefault()), on(c));
        if (!action.equals(DUE) || !on(c)) return;
        // Never into a call, a recording, a running macro or another watch mode.
        if (!WatchKeys.free() || Floater.running || c.getSystemService(AudioManager.class).getMode() != AudioManager.MODE_NORMAL) { again(c); return; }
        try { c.startForegroundService(new Intent(c, WatchKeys.class).setAction("water").putExtra("go", "due")); }
        catch (RuntimeException e) { Log.w("WaterAlarm", "not started"); again(c); }
    }
}
