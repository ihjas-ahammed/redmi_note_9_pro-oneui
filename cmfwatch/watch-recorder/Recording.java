package dev.local.watchrecorder;

import android.app.*;
import android.content.Intent;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.util.Log;
import java.io.IOException;
import java.util.Locale;

/** Dial 45. The root dial helper starts this private service while it holds SCO. */
public final class Recording extends Service {
    private static final String TAG = "WatchRecorder", CHANNEL = "watch_mic";
    private static final int ACTIVE = 45, RESULT = 46;
    private final Handler main = new Handler(Looper.getMainLooper());
    private NotificationManager notifications;
    private PowerManager.WakeLock cpu;
    private String token;
    private boolean started, finished;
    private volatile boolean closing, manual, muted;
    private volatile long elapsed;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        notifications = getSystemService(NotificationManager.class);
        NotificationChannel channel = new NotificationChannel(CHANNEL, "Watch recordings",
                NotificationManager.IMPORTANCE_LOW);
        channel.setSound(null, null);
        channel.enableVibration(false);
        notifications.createNotificationChannel(channel);
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        String key = i == null ? null : i.getStringExtra("token");
        if (token != null) {
            if (token.equals(key) && !closing) {
                if ("save".equals(i.getAction())) closing = true;
                if ("pause".equals(i.getAction())) manual = true;
                if ("resume".equals(i.getAction())) manual = false;
                update();
            }
            return START_NOT_STICKY;
        }
        // Stale notification actions must never initiate a new session.
        if (key == null || !key.matches("[a-f0-9-]{36}") || i.getAction() != null) {
            stopSelf(id);
            return START_NOT_STICKY;
        }
        token = key;
        notifications.cancel(RESULT);
        try {
            if (!notifications.areNotificationsEnabled()
                    || notifications.getNotificationChannel(CHANNEL).getImportance() == NotificationManager.IMPORTANCE_NONE)
                throw new IOException("Allow Watch Recorder notifications first");
            if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != 0)
                throw new IOException("Allow microphone access first");
            startForeground(ACTIVE, ongoing());
            cpu = getSystemService(PowerManager.class).newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK, "WatchRecorder:Capture");
            cpu.acquire(86460000L); // LocalLink enforces a 24-hour session limit.
            LocalLink.begin(this, token);
            awaitLink(SystemClock.elapsedRealtime() + 7000);
        } catch (Exception e) {
            Log.e(TAG, "Could not start", e);
            finishClip("Could not start recording", e.getMessage());
        }
        return START_NOT_STICKY;
    }

    private void awaitLink(long deadline) {
        if (closing || SystemClock.elapsedRealtime() >= deadline) {
            finishClip("Recording stopped", closing ? "No audio recorded" : "Watch unavailable");
        } else if (LocalLink.ready(this, token)) {
            new Thread(this::capture, "watch-mic").start();
        } else main.postDelayed(() -> awaitLink(deadline), 100);
    }

    private Notification.Builder notice(String title, String detail) {
        Intent library = new Intent(this, Main.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_recording).setColor(Main.RED)
                .setContentTitle(title).setContentText(detail).setOnlyAlertOnce(true)
                .setContentIntent(PendingIntent.getActivity(this, 0, library, PendingIntent.FLAG_IMMUTABLE))
                .setShowWhen(false);
    }

    private Notification.Action control(String label, String action) {
        Intent intent = new Intent(this, Recording.class).setAction(action)
                .setData(Uri.parse("watchrec:" + token)).putExtra("token", token);
        return new Notification.Action.Builder(null, label,
                PendingIntent.getService(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)).build();
    }

    private Notification ongoing() {
        String title = closing ? "Saving…" : !started ? "Connecting to CMF watch…"
                : manual ? "Recording paused" : muted ? "Watch muted" : "Recording from CMF watch";
        String text = muted ? "Unmute the watch to resume" : "Mute on watch to pause · Hang up to save";
        Notification.Builder b = notice(title, text).setOngoing(true)
                .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        if (started && !closing) {
            if (!manual && !muted) {
                b.setShowWhen(true).setWhen(System.currentTimeMillis() - elapsed).setUsesChronometer(true);
            } else b.setContentText(duration() + " · " + (manual ? "Resume from this notification" : text));
            if (manual) b.addAction(control("Resume", "resume"));
            else if (!muted) b.addAction(control("Pause", "pause"));
        }
        if (!closing) b.addAction(control("Stop & save", "save"));
        return b.build();
    }

    private void update() {
        if (!finished) notifications.notify(ACTIVE, ongoing());
    }

    private String duration() {
        long seconds = elapsed / 1000;
        return String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60);
    }

    private void capture() {
        AudioManager am = getSystemService(AudioManager.class);
        String title = "No audio received";
        String detail = "Check the watch connection";
        try (Clip clip = new Clip(this)) {
            AudioDeviceInfo input = null;
            // LocalLink validates the CMF output. Samsung may give its paired input a generic name.
            for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_INPUTS)) {
                if (d.getType() != AudioDeviceInfo.TYPE_BLUETOOTH_SCO) continue;
                if (input != null) throw new IOException("Multiple headset inputs");
                input = d;
            }
            if (input == null) throw new IOException("Watch mic unavailable");
            AudioRecord mic = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, Clip.RATE,
                    AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, 16000);
            try {
                if (!mic.setPreferredDevice(input)) throw new IOException("Could not select watch mic");
                mic.startRecording();
                Mute gate = new Mute();
                byte[] buf = new byte[640];
                long lastFrame = SystemClock.elapsedRealtime();
                boolean first = true;
                while (!closing) {
                    int n = mic.read(buf, 0, buf.length, AudioRecord.READ_NON_BLOCKING);
                    if (n < 0 || SystemClock.elapsedRealtime() - lastFrame > 2000) break;
                    if (n == 0) { Thread.sleep(8); continue; }
                    lastFrame = SystemClock.elapsedRealtime();
                    AudioDeviceInfo route = mic.getRoutedDevice();
                    if (route == null || route.getId() != input.getId() || !LocalLink.ready(this, token)) break;
                    AudioRecordingConfiguration config = mic.getActiveRecordingConfiguration();
                    if (config != null && config.isClientSilenced()) break;
                    boolean write = gate.accept(buf, n);
                    if (first || muted != gate.paused()) {
                        first = false;
                        muted = gate.paused();
                        main.post(() -> { started = true; update(); });
                    }
                    if (manual || !write) continue;
                    clip.write(buf, n);
                    elapsed = clip.millis();
                }
            } finally { mic.release(); }
            closing = true;
            main.post(() -> { LocalLink.stop(token); update(); });
            Uri saved = clip.save(this);
            if (saved != null) {
                title = "Recording saved · " + duration();
                detail = "Recordings / Voice Recorder";
            }
        } catch (Exception e) {
            title = "Recording failed";
            detail = e.getMessage();
            Log.e(TAG, title, e);
        }
        String result = title, message = detail;
        main.post(() -> finishClip(result, message));
    }

    private void finishClip(String title, String detail) {
        if (finished) return;
        finished = closing = true;
        LocalLink.stop(token);
        stopForeground(STOP_FOREGROUND_REMOVE);
        notifications.notify(RESULT, notice(title, detail).setAutoCancel(true).build());
        Log.i(TAG, title);
        stopSelf();
    }

    @Override public void onDestroy() {
        finished = closing = true;
        main.removeCallbacksAndMessages(null);
        if (token != null) LocalLink.stop(token);
        if (cpu != null && cpu.isHeld()) cpu.release();
        super.onDestroy();
    }
}
