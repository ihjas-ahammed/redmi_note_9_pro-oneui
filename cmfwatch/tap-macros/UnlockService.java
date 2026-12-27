package dev.local.macros;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.media.AudioManager;
import android.os.*;
import android.util.Log;

/**
 * Runs only while the widget says OFF: types the password when the screen wakes. Nothing here ever turns the
 * widget back ON or forgets the password; only a tap on the widget does. Two passwords that Android itself
 * counted as wrong only pause the typing until you unlock once, so it can never lock the phone out.
 */
public class UnlockService extends Service {
    private HandlerThread thread;
    private Handler worker;

    private final BroadcastReceiver screen = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_USER_PRESENT.equals(i.getAction())) worker.post(UnlockService.this::unlocked);
            else worker.post(UnlockService.this::unlock);
        }
    };

    /** Unlock now, for a crown mode that needs the screen. */
    static final String NOW = "now";

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        thread = new HandlerThread("unlock");
        thread.start();
        worker = new Handler(thread.getLooper());
        IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_USER_PRESENT);
        registerReceiver(screen, filter, Context.RECEIVER_NOT_EXPORTED);
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        startForeground(41, note("Lock screen is off", "Tap the widget to turn it back on"),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        worker.post(this::unlocked); // it may have been opened while this was not running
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

    private static final int WRONG_LIMIT = 2;

    private boolean open() {
        return !getSystemService(KeyguardManager.class).isKeyguardLocked();
    }

    /** Still something to open, and safe to type: screen lit, no ringing or active call. */
    private boolean wanted() {
        return LockWidget.skipping(this) && !open() && getSystemService(PowerManager.class).isInteractive()
                && getSystemService(AudioManager.class).getMode() == AudioManager.MODE_NORMAL;
    }

    /** Samsung's accidental touch screen, which takes the typing while the phone is in a pocket. */
    private static boolean covered() throws Exception {
        return AdbShell.run("dumpsys window | grep mCurrentFocus").contains("UnintentionalLcdOn");
    }

    private static boolean boxShown() throws Exception {
        return AdbShell.run("dumpsys activity service com.android.systemui/.SystemUIService CentralSurfacesImpl | grep 'isBouncerShowing()'").contains("true");
    }

    /** Wrong passwords Android has counted since the last unlock, or -1 if it does not say. */
    static int failures(String dump) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(numFailures|numDuplicateWrongGuesses)=(\\d+)").matcher(dump);
        int n = -1;
        while (m.find()) n = Math.max(n, 0) + Integer.parseInt(m.group(2));
        return n;
    }

    private static int failures() throws Exception { return failures(AdbShell.run("dumpsys lock_settings | grep -E 'numFailures|numDuplicateWrongGuesses'")); }

    /** Did that try use up one of Android's? If it does not say, assume so. */
    static boolean wrong(int before, int after) { return before < 0 || after < 0 || after > before; }

    /** The phone was opened, by you or by this: Android's count starts again, and so does ours. */
    private void unlocked() {
        if (!open()) return;
        wrongs(0);
        getSystemService(NotificationManager.class).cancel(42);
    }

    private int wrongs() { return LockWidget.prefs(this).getInt("wrong", 0); }
    private void wrongs(int n) { if (n != wrongs()) LockWidget.prefs(this).edit().putInt("wrong", n).commit(); }

    private void unlock() {
        try {
            for (int round = 0; round < 5 && wanted() && wrongs() < WRONG_LIMIT; round++) {
                for (int i = 0; i < 40 && wanted() && covered(); i++) Thread.sleep(700);
                if (!wanted()) return;
                AdbShell.run("wm dismiss-keyguard");
                boolean shown = false;
                for (int i = 0; i < 20 && wanted() && !(shown = boxShown()); i++) Thread.sleep(100);
                if (!shown) continue;
                Thread.sleep(300);
                if (!wanted() || covered()) continue;
                int before = failures();
                String password = LockSecret.load(this);
                // A second round first clears what may be left in the box.
                AdbShell.run((round == 0 ? "" : "input keyevent 123" + " 67".repeat(24) + "; ")
                        + "input text " + LockSecret.quote(password.replace(" ", "%s")) + "; input keyevent 66");
                for (int i = 0; i < 20 && !open(); i++) Thread.sleep(150);
                if (open()) return;
                if (!wrong(before, failures())) { Log.w("Unlock", "the typing did not arrive, round " + round); continue; }
                wrongs(wrongs() + 1);
                Log.w("Unlock", "Android refused the password, " + wrongs());
            }
            if (wanted() && wrongs() >= WRONG_LIMIT) tell("The saved password was refused", "Still OFF. Unlock once yourself, or tap here if you changed it.");
        } catch (java.security.GeneralSecurityException e) {
            Log.w("Unlock", "saved password unreadable: " + e.getClass().getSimpleName());
            tell("The saved password can't be read", "Still OFF. Unlock yourself, then tap here to enter it again.");
        } catch (Exception e) {
            Log.w("Unlock", "could not unlock: " + e.getClass().getSimpleName());
        }
    }

    private void tell(String title, String text) {
        Notification n = note(title, text);
        n.contentIntent = PendingIntent.getActivity(this, 42, new Intent(this, LockSetup.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        n.flags |= Notification.FLAG_AUTO_CANCEL;
        getSystemService(NotificationManager.class).notify(42, n);
    }

    @Override public void onDestroy() {
        unregisterReceiver(screen);
        thread.quitSafely();
    }
}
