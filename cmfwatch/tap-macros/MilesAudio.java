package dev.local.macros;

import android.app.Activity;
import android.media.*;
import android.os.SystemClock;
import android.widget.*;
import dev.local.watchrecorder.LocalLink;
import java.io.*;

/** Records the watch mic to an audio clip for Miles. Hang-up finishes it; the
 * root helper then shares files/miles/<token>.ogg to the Miles chat. */
final class MilesAudio {
    private final Activity activity;
    private final TextView label;
    private volatile boolean cancelled;

    MilesAudio(Activity activity, TextView label) {
        this.activity = activity;
        this.label = label;
    }

    void cancel() { cancelled = true; }
    private static long now() { return SystemClock.elapsedRealtime(); }
    private void display(String text) { activity.runOnUiThread(() -> label.setText(text)); }

    /** Delete clips older than a day (WhatsApp keeps its own copy once sent). */
    private static void prune(File dir) {
        File[] old = dir.listFiles();
        if (old != null) for (File f : old)
            if (System.currentTimeMillis() - f.lastModified() > 86400000L) f.delete();
    }

    /** Returns the finished clip, or null if nothing should be sent. */
    private File record(String token, File hangup) throws Exception {
        long deadline = now()+6500;
        while (!cancelled && !LocalLink.ready(activity) && now()<deadline) Thread.sleep(60);
        if (cancelled || !LocalLink.ready(activity)) return null;
        AudioManager audio = activity.getSystemService(AudioManager.class);
        AudioDeviceInfo input = null;
        for (AudioDeviceInfo d : audio.getDevices(AudioManager.GET_DEVICES_INPUTS)) {
            if (d.getType() != AudioDeviceInfo.TYPE_BLUETOOTH_SCO) continue;
            if (input != null) throw new IOException("Multiple headset inputs");
            input = d;
        }
        if (input == null) throw new IOException("No watch input");
        File dir = AudioShare.dir(activity);
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot create clip folder");
        prune(dir);
        File base = new File(activity.getCacheDir(), token);
        boolean sound = false;
        File done;
        try (MilesClip clip = new MilesClip(base)) {
            AudioRecord mic = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, MilesClip.RATE,
                    AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, 64000);
            try {
                if (!mic.setPreferredDevice(input)) throw new IOException("Cannot select headset");
                mic.startRecording();
                short[] data = new short[800];
                long update = 0;
                while (!cancelled && !hangup.exists() && LocalLink.ready(activity)) {
                    int n = mic.read(data, 0, data.length, AudioRecord.READ_BLOCKING);
                    if (hangup.exists()) break;
                    if (n <= 0) throw new IOException("Watch mic stopped");
                    AudioDeviceInfo route = mic.getRoutedDevice();
                    AudioRecordingConfiguration rec = mic.getActiveRecordingConfiguration();
                    if (route == null || route.getId()!=input.getId() || (rec!=null && rec.isClientSilenced()))
                        throw new IOException("Watch mic unavailable");
                    for (int i=0; i<n && !sound; i++) sound = Math.abs((int)data[i]) > 80;
                    clip.write(data, n);
                    if (now() >= update) {
                        long s = clip.millis()/1000;
                        display(String.format(java.util.Locale.US, "Miles  ·  Recording  %d:%02d\n\nHang up to send the voice note", s/60, s%60));
                        update = now()+250;
                    }
                }
            } finally { mic.release(); }
            if (cancelled || !hangup.exists() || !sound || clip.millis() < 700) {
                clip.file(base).delete();
                return null;
            }
            display("Miles  ·  Sending voice note…");
            clip.finish();
            done = clip.file(base);
        }
        File out = new File(dir, done.getName());
        if (!done.renameTo(out)) {
            // cache and files may differ in mount; copy instead
            try (InputStream in = new FileInputStream(done); OutputStream o = new FileOutputStream(out)) { in.transferTo(o); }
            done.delete();
        }
        return out;
    }

    void start(String token) {
        File hangup = new File(activity.getFilesDir(), token+".hangup");
        new Thread(() -> {
            File clip = null;
            try { clip = record(token, hangup); }
            catch (Exception e) { android.util.Log.e("MilesAudio","Recording failed",e); }
            boolean ok = clip != null && !cancelled;
            if (!ok && clip != null) clip.delete();
            activity.runOnUiThread(() -> {
                if (!ok) {
                    LocalLink.stop();
                    Toast.makeText(activity,"No voice note sent. Check watch audio and try again.",Toast.LENGTH_LONG).show();
                }
                activity.finish();
            });
        }, "miles-audio").start();
    }
}
