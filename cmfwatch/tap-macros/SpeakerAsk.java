package dev.local.macros;

import android.app.*;
import android.content.*;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.util.Log;
import android.view.*;
import android.widget.*;

/**
 * "Play on the speaker?": a card over the screen while it is in use, else a notification with the same button.
 * Neither goes to the watch. Also the receiver of the notification's button. Main thread only.
 */
public final class SpeakerAsk extends BroadcastReceiver {
    private static final int ID = 60;
    private static final long CARD = 20000;
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static View card;

    static boolean on(Context c) { return c.getSharedPreferences("speaker", 0).getBoolean("on", true); }
    static void on(Context c, boolean on) {
        c.getSharedPreferences("speaker", 0).edit().putBoolean("on", on).apply();
        if (!on) close(c);
    }

    @Override public void onReceive(Context c, Intent i) { yes(c); }

    private static void yes(Context c) {
        close(c);
        MusicBridge.speakerAllowed();
    }

    static void ask(Context c) {
        close(c);
        boolean inUse = c.getSystemService(PowerManager.class).isInteractive() && !c.getSystemService(KeyguardManager.class).isKeyguardLocked();
        if (inUse && Settings.canDrawOverlays(c)) {
            try { card(c); return; }
            catch (RuntimeException e) { Log.w("SpeakerAsk", "card: " + e); card = null; }
        }
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("speaker", "Speaker check", NotificationManager.IMPORTANCE_HIGH));
        PendingIntent play = PendingIntent.getBroadcast(c, 60, new Intent(c, SpeakerAsk.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        nm.notify(ID, new Notification.Builder(c, "speaker").setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
                .setContentTitle("Play on the phone speaker?").setContentText("No headphones are connected")
                .addAction(new Notification.Action.Builder(null, "Play", play).build())
                .setLocalOnly(true).setAutoCancel(true).setTimeoutAfter(5 * 60000).build());
    }

    static void close(Context c) {
        main.removeCallbacksAndMessages(null);
        c.getSystemService(NotificationManager.class).cancel(ID);
        if (card == null) return;
        try { c.getSystemService(WindowManager.class).removeView(card); }
        catch (RuntimeException e) { Log.w("SpeakerAsk", "close: " + e); }
        card = null;
    }

    private static void card(Context c) {
        float d = c.getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding((int) (20 * d), (int) (16 * d), (int) (20 * d), (int) (8 * d));
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(0xFF202124);
        shape.setCornerRadius(24 * d);
        box.setBackground(shape);
        TextView title = new TextView(c);
        title.setText("Play on the phone speaker?");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(17);
        box.addView(title);
        TextView text = new TextView(c);
        text.setText("No headphones are connected");
        text.setTextColor(0xFFBDC1C6);
        text.setTextSize(13);
        box.addView(text);
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.END);
        row.addView(button(c, "Not now", 0xFFBDC1C6, () -> close(c)));
        row.addView(button(c, "Play", 0xFF8AB4F8, () -> yes(c)));
        box.addView(row);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams((int) (300 * d), -2,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        p.y = (int) (96 * d);
        c.getSystemService(WindowManager.class).addView(box, p);
        card = box;
        main.postDelayed(() -> close(c), CARD);
    }

    private static View button(Context c, String label, int color, Runnable tap) {
        TextView v = new TextView(c);
        v.setText(label);
        v.setTextColor(color);
        v.setTextSize(15);
        int d = (int) c.getResources().getDisplayMetrics().density;
        v.setPadding(16 * d, 14 * d, 16 * d, 14 * d);
        v.setOnClickListener(x -> tap.run());
        return v;
    }
}
