package dev.local.macros;

import ai.meta.miles.api.MilesApi;
import android.app.*;
import android.content.Intent;
import android.os.*;
import android.util.Log;
import java.io.File;

/**
 * Root only (not exported): adds a watchface to a free place on the watch through Miles, or without a file only logs the list.
 * am start-foreground-service -n dev.local.macros/.FaceAdd [--es file /data/data/dev.local.macros/files/X.bin [--ez full true]]
 * The file must be one this app may read. --ei over ID puts it in the place of the face with that id, never of another.
 * --ez keypad true: it is the dial keyboard's face. --es show on|off instead: switches to the keypad face and back, as typing does.
 * full: also take the sixth and last place.
 */
public final class FaceAdd extends Service {
    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean busy;

    @Override public IBinder onBind(Intent i) { return null; }
    @Override public int onStartCommand(Intent i, int flags, int id) {
        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("watch_keys", "Watch keys", NotificationManager.IMPORTANCE_LOW));
        startForeground(51, new Notification.Builder(this, "watch_keys").setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setOngoing(true).setContentTitle("Watchface").build());
        if (busy) return START_NOT_STICKY;
        String show = i == null ? null : i.getStringExtra("show");
        if (show != null) { KeypadFace.want(this, show.equals("on")); main.postDelayed(this::stopSelf, 12000); return START_NOT_STICKY; }
        String file = i == null ? null : i.getStringExtra("file");
        boolean keypad = i != null && i.getBooleanExtra("keypad", false), full = i != null && i.getBooleanExtra("full", false);
        int over = i == null ? 0 : i.getIntExtra("over", 0);
        busy = true;
        new Thread(() -> {
            try {
                if (file == null) Log.w("FaceAdd", MilesApi.watch(this, "faces", null).toString());
                else {
                    int now = (over != 0 ? MilesApi.watch(this, "face_put", new File(file), "id", "" + over)
                            : MilesApi.watch(this, "face_add", new File(file), "full", "" + full)).getInt("id");
                    if (keypad) KeypadFace.prefs(this).edit().putInt("id", now).commit();
                    Log.w("FaceAdd", "ok " + now);
                }
            } catch (Exception e) { Log.w("FaceAdd", "failed: " + e.getMessage()); }
            main.post(this::stopSelf);
        }, "face").start();
        return START_NOT_STICKY;
    }
}
