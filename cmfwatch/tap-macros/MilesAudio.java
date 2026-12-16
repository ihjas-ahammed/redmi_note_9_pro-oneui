package dev.local.macros;

import android.app.*;
import android.content.Intent;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.util.Log;
import dev.local.watchrecorder.LocalLink;
import java.io.*;

/** Capture one clip without opening a window. Only a watch hang-up can release it to Miles.run. */
public final class MilesAudio extends Service {
    private static final String CHANNEL = "miles_voice";
    private static final int ACTIVE = 35, ERROR = 36;
    private NotificationManager notifications;
    private PowerManager.WakeLock cpu;
    private String token;
    private volatile boolean cancelled;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        notifications = getSystemService(NotificationManager.class);
        NotificationChannel channel = new NotificationChannel(CHANNEL, "Miles voice notes",
                NotificationManager.IMPORTANCE_LOW);
        channel.setSound(null, null);
        channel.enableVibration(false);
        notifications.createNotificationChannel(channel);
    }

    private Notification.Builder notice(String title, String text) {
        return new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle(title).setContentText(text).setOnlyAlertOnce(true).setShowWhen(false);
    }

    private Notification ongoing(boolean recording) {
        Intent discard = new Intent(this, MilesAudio.class).setAction("discard")
                .setData(Uri.parse("miles:" + token)).putExtra("token", token);
        Notification.Builder b = notice(recording ? "Miles · Recording" : "Miles · Connecting to watch…",
                "Hang up on the watch to send via WhatsApp")
                .setOngoing(true).setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
                .addAction(new Notification.Action.Builder(null, "Discard",
                        PendingIntent.getService(this, 0, discard, PendingIntent.FLAG_IMMUTABLE)).build());
        if (recording) b.setShowWhen(true).setWhen(System.currentTimeMillis()).setUsesChronometer(true);
        return b.build();
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        String key = i == null ? null : i.getStringExtra("token");
        if (token != null) {
            if (token.equals(key) && "discard".equals(i.getAction())) {
                cancelled = true;
                LocalLink.stop(token);
            }
            return START_NOT_STICKY;
        }
        // An old notification action must never start a new call.
        if (key == null || !key.matches("macro-note-[a-f0-9-]{36}") || i.getAction() != null) {
            stopSelf(id);
            return START_NOT_STICKY;
        }
        token = key;
        notifications.cancel(ERROR);
        try {
            if (!notifications.areNotificationsEnabled()
                    || notifications.getNotificationChannel(CHANNEL).getImportance() == NotificationManager.IMPORTANCE_NONE)
                throw new IOException("Allow Miles notifications first");
            if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != 0)
                throw new IOException("Allow microphone access first");
            startForeground(ACTIVE, ongoing(false));
            cpu = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "TapMacros:Miles");
            cpu.acquire(86460000L);
            LocalLink.begin(this, token);
            new Thread(this::capture, "miles-audio").start();
        } catch (Exception e) {
            Log.e("MilesAudio", "Could not start", e);
            finish(null);
        }
        return START_NOT_STICKY;
    }

    @Override public void onDestroy() {
        cancelled = true;
        if (token != null) LocalLink.stop(token);
        if (cpu != null && cpu.isHeld()) cpu.release();
        super.onDestroy();
    }

    private void capture() {
        File result = null;
        try { result = record(); }
        catch (Exception e) { Log.e("MilesAudio", "Recording failed", e); }
        File clip = result;
        getMainExecutor().execute(() -> finish(clip));
    }

    private File hangup() { return new File(getFilesDir(), token + ".hangup"); }

    private void finish(File clip) {
        LocalLink.stop(token);
        // Publish by rename in the same directory, after closing the muxer.
        // Serialize with Discard on the main thread. Root never sees a partial clip.
        boolean published = clip != null && !cancelled && hangup().isFile()
                && clip.renameTo(new File(clip.getParentFile(), token + (clip.getName().endsWith(".ogg") ? ".ogg" : ".m4a")));
        if (clip != null && !published) clip.delete();
        stopForeground(STOP_FOREGROUND_REMOVE);
        if (!published && !cancelled) {
            notifications.notify(ERROR, notice("Miles · No voice note sent",
                    "Check the watch microphone and try again").build());
        }
        stopSelf();
    }

    private static long now() { return SystemClock.elapsedRealtime(); }

    private File record() throws Exception {
        File hangup = hangup();
        long deadline = now() + 6500;
        while (!cancelled && !LocalLink.ready(this, token) && now() < deadline) Thread.sleep(60);
        if (cancelled || !LocalLink.ready(this, token)) return null;
        AudioManager audio = getSystemService(AudioManager.class);
        AudioDeviceInfo input = null;
        for (AudioDeviceInfo d : audio.getDevices(AudioManager.GET_DEVICES_INPUTS)) {
            if (d.getType() != AudioDeviceInfo.TYPE_BLUETOOTH_SCO) continue;
            if (input != null) throw new IOException("Multiple headset inputs");
            input = d;
        }
        if (input == null) throw new IOException("No watch input");
        File dir = AudioShare.dir(this);
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot create clip folder");
        File[] old = dir.listFiles();
        if (old != null) for (File f : old)
            if (System.currentTimeMillis() - f.lastModified() > 86400000L) f.delete();
        File base = new File(dir, token + ".part");
        boolean sound = false, complete = false;
        try (MilesClip clip = new MilesClip(base)) {
            AudioRecord mic = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, MilesClip.RATE,
                    AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, 64000);
            try {
                if (!mic.setPreferredDevice(input)) throw new IOException("Cannot select headset");
                mic.startRecording();
                short[] data = new short[800];
                long lastFrame = now();
                boolean first = true;
                while (!cancelled && !hangup.exists() && LocalLink.ready(this, token)) {
                    int n = mic.read(data, 0, data.length, AudioRecord.READ_NON_BLOCKING);
                    if (hangup.exists()) break;
                    if (n < 0 || now() - lastFrame > 2000) throw new IOException("Watch mic stopped");
                    if (n == 0) { Thread.sleep(10); continue; }
                    lastFrame = now();
                    AudioDeviceInfo route = mic.getRoutedDevice();
                    AudioRecordingConfiguration rec = mic.getActiveRecordingConfiguration();
                    if (route == null || route.getId() != input.getId() || (rec != null && rec.isClientSilenced()))
                        throw new IOException("Watch mic unavailable");
                    for (int i = 0; i < n && !sound; i++) sound = Math.abs((int)data[i]) > 80;
                    clip.write(data, n);
                    if (first) {
                        first = false;
                        notifications.notify(ACTIVE, ongoing(true));
                    }
                }
            } finally { mic.release(); }
            if (!Miles.canPublish(hangup.isFile(), cancelled, sound, clip.millis())) return null;
            clip.finish();
            complete = true;
            return clip.file(base);
        } finally {
            if (!complete) {
                new File(base + ".ogg").delete();
                new File(base + ".m4a").delete();
            }
        }
    }
}
