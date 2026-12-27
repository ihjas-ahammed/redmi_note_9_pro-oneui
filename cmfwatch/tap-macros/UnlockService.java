package dev.local.macros;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.media.AudioManager;
import android.os.*;

/** Runs only while the widget says OFF: types the password when the screen wakes. */
public class UnlockService extends Service {
    private HandlerThread thread;
    private Handler worker;

    private final BroadcastReceiver screen = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { worker.post(UnlockService.this::unlock); }
    };

    /** Unlock now, for a crown mode that needs the screen. */
    static final String NOW = "now";

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        thread = new HandlerThread("unlock");
        thread.start();
        worker = new Handler(thread.getLooper());
        registerReceiver(screen, new IntentFilter(Intent.ACTION_SCREEN_ON), Context.RECEIVER_NOT_EXPORTED);
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        startForeground(41, note("Lock screen is off", "Tap the widget to turn it back on"),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        if (i != null && NOW.equals(i.getAction())) worker.post(() -> {
            // The watch dial that asked may still be ending its call.
            for (int n = 0; n < 20 && getSystemService(AudioManager.class).getMode() != AudioManager.MODE_NORMAL; n++) android.os.SystemClock.sleep(150);
            unlock();
        });
        return START_STICKY;
    }

    private Notification note(String title, String text) {
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("lock", "Auto-unlock", NotificationManager.IMPORTANCE_LOW));
        return new Notification.Builder(this, "lock").setSmallIcon(android.R.drawable.ic_lock_idle_lock)
                .setContentTitle(title).setContentText(text).build();
    }

    private void unlock() {
        KeyguardManager keyguard = getSystemService(KeyguardManager.class);
        // Never type over a ringing or active call.
        if (!LockWidget.skipping(this) || !keyguard.isKeyguardLocked()
                || getSystemService(AudioManager.class).getMode() != AudioManager.MODE_NORMAL) return;
        try {
            String password = LockSecret.load(this);
            AdbShell.run("wm dismiss-keyguard");
            Thread.sleep(500);
            if (!keyguard.isKeyguardLocked() || !getSystemService(PowerManager.class).isInteractive()) return;
            AdbShell.run("input text " + LockSecret.quote(password.replace(" ", "%s")) + "; input keyevent 66");
            for (int i = 0; i < 20 && keyguard.isKeyguardLocked(); i++) Thread.sleep(150);
            // One failed try turns this off, so a changed password can never lock the phone out.
            if (keyguard.isKeyguardLocked() && getSystemService(PowerManager.class).isInteractive()) {
                LockSecret.clear(this);
                LockWidget.set(this, false);
                getSystemService(NotificationManager.class).notify(42,
                        note("Auto-unlock stopped", "It did not unlock. Tap the widget to set it up again."));
            }
        } catch (Exception e) {
            android.util.Log.w("Unlock", "could not unlock: " + e.getClass().getSimpleName());
        }
    }

    @Override public void onDestroy() {
        unregisterReceiver(screen);
        thread.quitSafely();
    }
}
