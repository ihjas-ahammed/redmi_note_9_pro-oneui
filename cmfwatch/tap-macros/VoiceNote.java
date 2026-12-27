package dev.local.macros;

import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.media.*;
import android.os.*;
import android.util.Log;
import java.io.*;

/**
 * Records one voice message through AssistantMic for the chat that is open in 66. It waits for Assistant, listens until
 * told to stop, and a closed microphone only pauses it. Nothing is ever sent from here: ScrollMode does that on a hold.
 */
public final class VoiceNote extends Service {
    static final int WAIT = 0, TALK = 1, MUTE = 2, LOST = 3, SAVED = 4, FAILED = 5;
    interface Listener { void note(int state, long millis, String detail); }

    private static final String CHANNEL = "voice_note";
    private static final long LONGEST = 3600000;
    private static volatile Listener listener;
    private static volatile String token;           // the recording asked for, so an old start does nothing
    private static volatile boolean muted, stop, send;

    /** Root starts it, since Android gives the microphone only to a service with that kind of caller. Not on the main thread. */
    static void begin(Context c, Listener l) throws IOException {
        listener = l;
        muted = stop = send = false;
        token = "voice-" + java.util.UUID.randomUUID();
        String out = AdbShell.run("am start-foreground-service -n dev.local.macros/.VoiceNote --es token " + token + " 2>&1");
        if (out.contains("Error")) throw new IOException(out.trim());
    }
    static void mute(boolean on) { muted = on; }
    static boolean muted() { return muted; }
    static void finish(boolean keep) { send = keep; stop = true; }
    /** For a mode that ends: no more events, and what was recorded is thrown away. */
    static void drop() { listener = null; finish(false); }

    private PowerManager.WakeLock cpu;
    private boolean running;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Voice message being recorded", NotificationManager.IMPORTANCE_LOW);
        ch.setSound(null, null);
        nm.createNotificationChannel(ch);
        startForeground(37, new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle("Voice message").setContentText("Controlled from the watch").setOngoing(true).build());
        String mine = i == null ? null : i.getStringExtra("token");
        if (running) return START_NOT_STICKY;
        if (mine == null || !mine.equals(token) || stop) { stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); return START_NOT_STICKY; }
        running = true;
        cpu = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tapmacros:voice");
        cpu.acquire(LONGEST + 60000);
        new Thread(() -> { record(mine); getMainExecutor().execute(() -> { stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); }); }, "voice-note").start();
        return START_NOT_STICKY;
    }

    @Override public void onDestroy() {
        stop = true;
        if (cpu != null && cpu.isHeld()) cpu.release();
        super.onDestroy();
    }

    private int told = -1;
    private void tell(int state, long millis, String detail) {
        if (state == told) return;
        told = state;
        Listener l = listener;
        if (l != null) new Handler(Looper.getMainLooper()).post(() -> l.note(state, millis, detail));
    }

    private void record(String name) {
        AssistantMic route = new AssistantMic(this);
        AudioRecord mic = null;
        MilesClip clip = null;
        File dir = AudioShare.dir(this), base = new File(dir, name + ".part");
        boolean sound = false, kept = false;
        long begun = SystemClock.elapsedRealtime(), frame = 0;
        try {
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot create clip folder");
            File[] old = dir.listFiles();
            if (old != null) for (File f : old) if (System.currentTimeMillis() - f.lastModified() > 86400000L) f.delete();
            short[] data = new short[800];
            while (!stop && SystemClock.elapsedRealtime() - begun < LONGEST) {
                AudioDeviceInfo in = route.input();
                if (in == null) {
                    if (mic != null) { mic.release(); mic = null; }
                    tell(clip == null ? WAIT : LOST, clip == null ? 0 : clip.millis(), "");
                    Thread.sleep(120);
                    continue;
                }
                if (mic == null) {
                    mic = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, MilesClip.RATE,
                            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, 64000);
                    mic.setPreferredDevice(in);
                    mic.startRecording();
                    frame = SystemClock.elapsedRealtime();
                }
                int n = mic.read(data, 0, data.length, AudioRecord.READ_NON_BLOCKING);
                AudioDeviceInfo from = mic.getRoutedDevice();
                AudioRecordingConfiguration now = mic.getActiveRecordingConfiguration();
                // Never record the phone's own microphone in its place.
                boolean wrong = from != null && from.getType() != AudioDeviceInfo.TYPE_BLUETOOTH_SCO || now != null && now.isClientSilenced();
                if (n < 0 || SystemClock.elapsedRealtime() - frame > 3000) { // the link changed under it: open it again
                    mic.release();
                    mic = null;
                    tell(clip == null ? WAIT : LOST, clip == null ? 0 : clip.millis(), "");
                    Thread.sleep(300);
                    continue;
                }
                if (n == 0 || from == null || wrong) { Thread.sleep(10); continue; }
                frame = SystemClock.elapsedRealtime();
                if (clip == null) clip = new MilesClip(base);
                if (muted) { tell(MUTE, clip.millis(), ""); continue; }
                tell(TALK, clip.millis(), "");
                for (int k = 0; k < n && !sound; k++) sound = Math.abs((int) data[k]) > 80;
                clip.write(data, n);
            }
            if (mic != null) { mic.release(); mic = null; }
            if (!stop) send = false; // an hour went by: keep nothing by accident
            long millis = clip == null ? 0 : clip.millis();
            if (!send) { tell(FAILED, millis, ""); return; }
            if (clip == null || !sound || millis < 700) { tell(FAILED, millis, "Nothing was heard"); return; }
            clip.finish();
            File done = clip.file(base), to = new File(dir, name + (done.getName().endsWith(".ogg") ? ".ogg" : ".m4a"));
            clip.close();
            clip = null;
            if (!done.renameTo(to)) throw new IOException("Cannot save the clip");
            kept = true;
            Log.w("VoiceNote", "saved " + millis + " ms, " + to.length() / 1024 + " KB");
            tell(SAVED, millis, to.getName());
        } catch (Exception e) {
            Log.w("VoiceNote", e);
            tell(FAILED, 0, "Recording failed");
        } finally {
            if (mic != null) mic.release();
            if (clip != null) try { clip.close(); } catch (Exception ignored) {}
            if (!kept) { new File(base + ".ogg").delete(); new File(base + ".m4a").delete(); }
        }
    }
}
