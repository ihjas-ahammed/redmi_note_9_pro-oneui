package dev.local.macros;

import android.app.*;
import android.content.*;
import android.util.Log;
import android.widget.Toast;
import java.time.*;

/**
 * The notification of cool mode (phone-fixes/cool-mode, which starts this as root) for as long as the phone is dim and slow, with
 * buttons for when the screen is fine: off for an hour or until midnight. Only on the phone, not on the watch.
 */
public final class CoolNote extends BroadcastReceiver {
    private static final int ID = 61;
    private static final String DIR = "/data/cool-mode/";

    /** Writes until when it stays off, and wakes the script so that it puts everything back at once. */
    static String off(long until) { return "echo " + until + " > " + DIR + "pause && kill -USR1 $(cat " + DIR + "pid) && echo ok"; }
    static long until(ZonedDateTime now, boolean today) {
        return (today ? now.toLocalDate().plusDays(1).atStartOfDay(now.getZone()) : now.plusHours(1)).toEpochSecond();
    }

    @Override public void onReceive(Context c, Intent i) {
        String state = i.getStringExtra("state");
        if ("on".equals(state)) show(c, "10% bright and a slower CPU, because of fault taps on the screen");
        else if ("off".equals(state)) c.getSystemService(NotificationManager.class).cancel(ID);
        else if (i.getAction() != null) {
            boolean today = i.getAction().equals("today");
            long until = until(ZonedDateTime.now(), today);
            PendingResult wait = goAsync();
            new Thread(() -> {
                boolean ok = false;
                try { ok = AdbShell.run(off(until)).contains("ok"); }
                catch (Exception e) { Log.w("CoolNote", "not off: " + e); }
                boolean done = ok;
                c.getMainExecutor().execute(() -> {
                    if (done) {
                        c.getSystemService(NotificationManager.class).cancel(ID);
                        Toast.makeText(c, "Cooling down is off " + (today ? "for today" : "for an hour"), Toast.LENGTH_LONG).show();
                    } else show(c, "Could not turn it off. Try again");
                    wait.finish();
                });
            }, "cool").start();
        }
    }

    private static void show(Context c, String text) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("cool", "Cooling down", NotificationManager.IMPORTANCE_DEFAULT));
        Notification.Builder b = new Notification.Builder(c, "cool").setSmallIcon(android.R.drawable.ic_menu_day)
                .setContentTitle("Cooling down").setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text))
                .setOngoing(true).setOnlyAlertOnce(true).setLocalOnly(true);
        for (String[] a : new String[][]{{"hour", "Off for an hour"}, {"today", "Off for today"}})
            b.addAction(new Notification.Action.Builder(null, a[1], PendingIntent.getBroadcast(c, 61,
                    new Intent(c, CoolNote.class).setAction(a[0]), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT)).build());
        nm.notify(ID, b.build());
    }
}
