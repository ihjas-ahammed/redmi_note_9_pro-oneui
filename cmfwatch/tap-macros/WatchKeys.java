package dev.local.macros;

import android.app.*;
import android.content.*;
import android.graphics.Rect;
import android.os.*;
import android.provider.Settings;
import android.view.WindowManager;
import java.io.File;
import java.util.LinkedHashSet;

/** Short opt-in sessions. Only the paired reCMF process receives the reply capability. */
public final class WatchKeys extends Service {
    private static final String REMOTE = "dev.recmf.debug", CHANNEL = "watch_keys";
    static WatchKeys active;
    static Runnable listener;
    static String status = "Ready to test", last = "No keys received yet";
    static final LinkedHashSet<Integer> seen = new LinkedHashSet<>();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Messenger peer = new Messenger(new Handler(Looper.getMainLooper(), this::receive));
    private final Runnable timeout = () -> finish("No response. Check reCMF is connected.");
    private int remoteUid, count;
    private boolean run, ready, busy;
    private volatile boolean closed;
    private long lastAction, deadline;

    @Override public IBinder onBind(Intent i) { return null; }

    private void update(String text) {
        status = text;
        if (listener != null) listener.run();
    }
    private void control(boolean start) {
        Intent cmd = new Intent(REMOTE + ".CROWN").setPackage(REMOTE)
                .putExtra("peer", peer).putExtra("start", start);
        sendBroadcast(cmd, null, BroadcastOptions.makeBasic().setShareIdentityEnabled(true).toBundle());
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (i == null || "stop".equals(i.getAction())) {
            if (active == this) finish("Stopped"); else stopSelf();
            return START_NOT_STICKY;
        }
        if (active != null || closed) return START_NOT_STICKY;
        run = "run".equals(i.getAction());
        active = this;
        last = "Waiting for the first key";
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Watch keys", NotificationManager.IMPORTANCE_LOW));
        if (!nm.areNotificationsEnabled() || nm.getNotificationChannel(CHANNEL).getImportance() == NotificationManager.IMPORTANCE_NONE) {
            finish("Allow Watch keys notifications to use Stop");
            return START_NOT_STICKY;
        }
        PendingIntent stop = PendingIntent.getService(this, 0,
                new Intent(this, WatchKeys.class).setAction("stop"), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent show = PendingIntent.getActivity(this, 47, new Intent(this, Main.class)
                .putExtra("keys", true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        startForeground(47, new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setOngoing(true).setContentTitle(run ? "Watch keys enabled" : "Testing watch keys")
                .setContentText(run ? "Mappings active for up to 15 minutes" : "Actions off · 2 minutes")
                .setContentIntent(show).addAction(new Notification.Action.Builder(null, "Stop", stop).build()).build());
        try {
            remoteUid = getPackageManager().getPackageUid(REMOTE, 0);
            update("Connecting through reCMF…");
            main.postDelayed(timeout, 15000);
            long duration = (run ? 15 : 2) * 60000L;
            deadline = SystemClock.elapsedRealtime() + duration;
            main.postDelayed(() -> finish("Session ended"), duration);
            control(true);
        } catch (Exception e) { finish("Check the patched reCMF installation"); }
        return START_NOT_STICKY;
    }

    void finish(String message) {
        if (closed) return;
        closed = true;
        main.removeCallbacksAndMessages(null);
        if (active == this) {
            active = null;
            try { control(false); } catch (RuntimeException ignored) {}
            update(message);
        }
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }
    @Override public void onDestroy() {
        if (!closed && active == this) finish("Stopped");
        super.onDestroy();
    }

    private boolean receive(Message m) {
        if (closed || active != this || m.sendingUid != remoteUid) return true;
        if (SystemClock.elapsedRealtime() >= deadline) { finish("Session ended"); return true; }
        if (m.what == 0) finish(m.getData().getString("status", "Stopped"));
        if (m.what == 1) {
            main.removeCallbacks(timeout);
            ready = true;
            update(run ? "Listening · mappings on" : "Listening · test only");
        }
        if (m.what == 2 && ready) {
            int code = m.arg1;
            if (seen.size() < 40) seen.add(code);
            last = (++count) + " received  ·  " + KeyPanel.name(code) + "  ·  0x" + Integer.toHexString(code);
            if (listener != null) listener.run();
            if (run) act(getSharedPreferences("watchKeys", 0).getString(Integer.toString(code), ""));
        }
        return true;
    }

    private boolean allowed() {
        return !closed && SystemClock.elapsedRealtime() < deadline
                && getSystemService(PowerManager.class).isInteractive()
                && !getSystemService(KeyguardManager.class).isKeyguardLocked();
    }

    private void act(String action) {
        if (action.isEmpty() || busy || Floater.running || !allowed()) return;
        long now = SystemClock.elapsedRealtime();
        if (now - lastAction < 120) return; // collapse buffered bursts
        lastAction = now;
        if (action.startsWith("macro:")) {
            String name = action.substring(6);
            if (!name.matches("[A-Za-z0-9_-]+") || !new File(Floater.macroDir(this), name + ".mac").isFile()
                    || !Settings.canDrawOverlays(this) || WatchScript.isScript(Floater.readMeta(this, name))) {
                finish("Check saved macro and overlay permission");
                return;
            }
            try {
                startService(new Intent(this, Floater.class).putExtra("mode", "play").putExtra("name", name));
            } catch (RuntimeException e) { finish("Could not start playback"); }
            return;
        }
        Rect bounds = getSystemService(WindowManager.class).getMaximumWindowMetrics().getBounds();
        String cmd = KeyCommand.build(action, bounds.centerX(), bounds.centerY());
        if (cmd == null) { finish("Choose a new mapping"); return; }
        busy = true;
        new Thread(() -> {
            try {
                if (allowed() && !"done".equals(AdbShell.run(cmd + " >/dev/null 2>&1 && echo done")))
                    main.post(() -> finish("Android rejected this action"));
            } catch (Exception e) { main.post(() -> finish("Phone input service unavailable")); }
            finally { main.post(() -> busy = false); }
        }, "WatchKey").start();
    }
}
