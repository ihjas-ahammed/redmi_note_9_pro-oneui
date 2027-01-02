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
        set(c, Water.next(System.currentTimeMillis(), TimeZone.getDefault()), on, 0, -1);
    }
    /** Answered, also by 664: the next one is the next on the clock. */
    static void done(Context c) { on(c, on(c)); }
    /** The watch was busy or away. asked: cards of this reminder so far; had: glasses in Miles at its first one, -1 when not known. */
    static void again(Context c, int asked, int had) { sooner(c, Water.later(System.currentTimeMillis(), TimeZone.getDefault()), asked, had); }
    static void unanswered(Context c, long shown, int asked, int had) {
        long at = Water.repeat(shown, System.currentTimeMillis(), TimeZone.getDefault(), asked);
        if (at > 0) sooner(c, at, asked, had);
    }
    private static void sooner(Context c, long at, int asked, int had) {
        boolean next = at == Water.next(System.currentTimeMillis(), TimeZone.getDefault()); // the next reminder counts anew
        Log.i("WaterAlarm", "again in " + (at - System.currentTimeMillis()) / 1000 + " s, cards so far " + asked);
        set(c, at, on(c), next ? 0 : asked, next ? -1 : had);
    }

    private static void set(Context c, long at, boolean on, int asked, int had) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent p = PendingIntent.getBroadcast(c, 51, new Intent(c, WaterAlarm.class).setAction(DUE).putExtra("asked", asked).putExtra("had", had), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        if (on) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p); else am.cancel(p);
    }

    @Override public void onReceive(Context c, Intent i) {
        String action = String.valueOf(i.getAction());
        int asked = i.getIntExtra("asked", 0), had = i.getIntExtra("had", -1);
        done(c);
        if (!action.equals(DUE) || !on(c)) return;
        // Never into a call, a recording, a running macro or another watch mode.
        if (!WatchKeys.free() || Floater.running || c.getSystemService(AudioManager.class).getMode() != AudioManager.MODE_NORMAL) { again(c, asked, had); return; }
        try { c.startForegroundService(new Intent(c, WatchKeys.class).setAction("water").putExtra("go", "due " + asked + " " + had)); }
        catch (RuntimeException e) { Log.w("WaterAlarm", "not started"); again(c, asked, had); }
    }
}
