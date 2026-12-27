package dev.local.macros;

import android.app.*;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Test hook (root/adb only, not exported): am broadcast -n dev.local.macros/.Notify --es text "hi" [--ez reply true] */
public class Notify extends BroadcastReceiver {
    static final String TEST_CHANNEL = "test";

    @Override public void onReceive(Context c, Intent i) {
        android.os.Bundle answer = RemoteInput.getResultsFromIntent(i);
        if (answer != null) {
            android.util.Log.w("NotifyTest", "reply received: " + answer.getCharSequence("answer"));
            c.getSystemService(NotificationManager.class).cancel(8);
            return;
        }
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(TEST_CHANNEL, "Test", NotificationManager.IMPORTANCE_HIGH));
        String t = i.getStringExtra("text");
        Notification.Builder b = new Notification.Builder(c, TEST_CHANNEL).setSmallIcon(android.R.drawable.stat_notify_chat)
                .setContentTitle("Tap Macros test").setContentText(t == null ? "test" : t)
                .setCategory(Notification.CATEGORY_MESSAGE);
        if (i.getBooleanExtra("reply", false)) b.addAction(new Notification.Action.Builder(null, "Reply",
                PendingIntent.getBroadcast(c, 8, new Intent(c, Notify.class), PendingIntent.FLAG_MUTABLE | PendingIntent.FLAG_UPDATE_CURRENT))
                .addRemoteInput(new RemoteInput.Builder("answer").setLabel("Reply").build()).build());
        nm.notify(8, b.build());
    }
}
