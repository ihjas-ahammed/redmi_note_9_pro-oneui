package dev.local.macros;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.*;
import android.widget.RemoteViews;

/**
 * Home widget: "Lock screen ON / OFF". OFF keeps the real credential (and fingerprints and
 * encryption) untouched and has UnlockService type it in when the screen wakes.
 */
public class LockWidget extends AppWidgetProvider {
    static final String TOGGLE = "dev.local.macros.LOCK_TOGGLE";

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("lock", Context.MODE_PRIVATE); }

    static boolean skipping(Context c) { return prefs(c).getBoolean("skip", false); }

    static void set(Context c, boolean skip) {
        prefs(c).edit().putBoolean("skip", skip).commit();
        Intent service = new Intent(c, UnlockService.class);
        if (skip) c.startForegroundService(service);
        else c.stopService(service);
        refresh(c);
    }

    /** While the widget says OFF its service must run: after a restart, an update, or if Android ended it. */
    static void ensure(Context c) {
        if (skipping(c)) try { c.startForegroundService(new Intent(c, UnlockService.class)); }
        catch (Exception e) { android.util.Log.w("Unlock", "could not start: " + e.getClass().getSimpleName()); }
    }

    static void refresh(Context c) {
        AppWidgetManager manager = AppWidgetManager.getInstance(c);
        RemoteViews views = new RemoteViews(c.getPackageName(),
                c.getResources().getIdentifier("lock_widget", "layout", c.getPackageName()));
        int id = c.getResources().getIdentifier("lock_toggle", "id", c.getPackageName());
        boolean skip = skipping(c);
        views.setTextViewText(id, skip ? "Lock screen: OFF" : "Lock screen: ON");
        views.setTextColor(id, skip ? 0xFFFF8177 : 0xFF84E4B5);
        views.setOnClickPendingIntent(id, PendingIntent.getBroadcast(c, 0,
                new Intent(c, LockWidget.class).setAction(TOGGLE),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        manager.updateAppWidget(new ComponentName(c, LockWidget.class), views);
    }

    @Override public void onUpdate(Context c, AppWidgetManager manager, int[] ids) { refresh(c); }

    @Override public void onReceive(Context c, Intent i) {
        String action = i.getAction();
        if (TOGGLE.equals(action)) {
            if (skipping(c)) set(c, false);
            else if (LockSecret.saved(c)) set(c, true);
            else c.startActivity(new Intent(c, LockSetup.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } else if (Intent.ACTION_BOOT_COMPLETED.equals(action) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            ensure(c);
            refresh(c);
        } else super.onReceive(c, i);
    }
}
