package dev.local.macros;

import android.app.*;
import android.content.Intent;
import android.os.*;
import android.util.Log;

/**
 * Root only (not exported): adds a watchface to a free place on the watch, or without a file only logs the list.
 * am start-foreground-service -n dev.local.macros/.FaceAdd [--es file /data/data/dev.recmf.debug/cache/X.bin]
 */
public final class FaceAdd extends Service implements LinkClient.Listener {
    private LinkClient link;
    private String file;
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override public IBinder onBind(Intent i) { return null; }
    @Override public int onStartCommand(Intent i, int flags, int id) {
        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("watch_keys", "Watch keys", NotificationManager.IMPORTANCE_LOW));
        startForeground(51, new Notification.Builder(this, "watch_keys").setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setOngoing(true).setContentTitle("Watchface").build());
        if (link != null) return START_NOT_STICKY;
        file = i == null ? null : i.getStringExtra("file");
        link = new LinkClient(this, this);
        return START_NOT_STICKY;
    }
    @Override public void ready() { if (file == null) link.send(WatchLink.FACES); else link.send(WatchLink.ADD, 0, 0, file); }
    @Override public void failed(String why) { text(why); }
    @Override public void text(String s) { Log.w("FaceAdd", s); main.post(this::stopSelf); }
    @Override public void onDestroy() { if (link != null) link.leave(); super.onDestroy(); }
}
