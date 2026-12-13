package dev.local.macros;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Test hook (root/adb only, not exported): am broadcast -n dev.local.macros/.Notify --es text "hi" */
public class Notify extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("test", "Test", NotificationManager.IMPORTANCE_HIGH));
        String t = i.getStringExtra("text");
        nm.notify(8, new Notification.Builder(c, "test").setSmallIcon(android.R.drawable.stat_notify_chat)
                .setContentTitle("Tap Macros test").setContentText(t == null ? "test" : t)
                .setCategory(Notification.CATEGORY_MESSAGE).build());
    }
}
