package dev.local.macros;

import android.app.*;
import android.content.Intent;
import android.os.*;
import android.util.Log;

/**
 * Root only (not exported): adds a watchface to a free place on the watch, or without a file only logs the list.
 * am start-foreground-service -n dev.local.macros/.FaceAdd [--es file /data/data/dev.recmf.debug/cache/X.bin [--ez full true]]
 * --ei over ID puts it in the place of the face with that id, never of another. --ez keypad true: it is the dial keyboard's face.
 * --es show on|off instead: switches to the keypad face and back, as typing does.
 * full: ask the watch even when it has no free place left; it then refuses at the end.
 */
public final class FaceAdd extends Service implements LinkClient.Listener {
    private LinkClient link;
    private String file;
    private boolean full, keypad;
    private int over;
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override public IBinder onBind(Intent i) { return null; }
    @Override public int onStartCommand(Intent i, int flags, int id) {
        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("watch_keys", "Watch keys", NotificationManager.IMPORTANCE_LOW));
        startForeground(51, new Notification.Builder(this, "watch_keys").setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setOngoing(true).setContentTitle("Watchface").build());
        if (link != null) return START_NOT_STICKY;
        String show = i == null ? null : i.getStringExtra("show");
        if (show != null) { KeypadFace.want(this, show.equals("on")); main.postDelayed(this::stopSelf, 12000); return START_NOT_STICKY; }
        file = i == null ? null : i.getStringExtra("file");
        keypad = i != null && i.getBooleanExtra("keypad", false);
        over = i == null ? 0 : i.getIntExtra("over", 0);
        full = i != null && i.getBooleanExtra("full", false);
        link = new LinkClient(this, this);
        return START_NOT_STICKY;
    }
    @Override public void ready() { if (file == null) link.send(WatchLink.FACES); else if (over != 0) link.send(WatchLink.PUT, over, 0, file); else link.send(WatchLink.ADD, 0, full ? 1 : 0, file); }
    @Override public void failed(String why) { text(why); }
    @Override public void text(String s) { Log.w("FaceAdd", s);
        if (keypad && s.startsWith("ok ")) KeypadFace.prefs(this).edit().putInt("id", Integer.parseInt(s.substring(3))).commit();
        main.post(this::stopSelf); }
    @Override public void onDestroy() { if (link != null) link.leave(); super.onDestroy(); }
}
