package dev.local.macros;

import android.app.Activity;
import android.media.*;
import android.os.SystemClock;
import android.widget.*;
import dev.local.watchrecorder.LocalLink;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Online English dictation in the foreground activity. Audio stays in memory. */
final class Dictation {
    private final Activity activity;
    private final TextView label;
    private volatile boolean cancelled;

    Dictation(Activity activity, TextView label) {
        this.activity = activity;
        this.label = label;
    }

    void cancel() { cancelled = true; }
    private static long now() { return SystemClock.elapsedRealtime(); }

    private void display(String text) { activity.runOnUiThread(() -> label.setText(text)); }

    private String listen(File hangup) throws Exception {
        long deadline = now()+6500;
        while (!cancelled && !LocalLink.ready(activity) && now()<deadline) Thread.sleep(60);
        if (cancelled || !LocalLink.ready(activity)) return "";
        AudioManager audio = activity.getSystemService(AudioManager.class);
        AudioDeviceInfo input = null;
        for (AudioDeviceInfo d : audio.getDevices(AudioManager.GET_DEVICES_INPUTS)) {
            if (d.getType() != AudioDeviceInfo.TYPE_BLUETOOTH_SCO) continue;
            if (input != null) throw new IOException("Multiple headset inputs");
            input = d;
        }
        if (input == null) throw new IOException("No watch input");
        try (GoogleSpeech google = new GoogleSpeech(activity)) {
            AudioRecord mic = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, 16000,
                    AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, 64000);
            long frames = 0;
            boolean sound = false;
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
                    AudioRecordingConfiguration recording = mic.getActiveRecordingConfiguration();
                    if (route == null || route.getId()!=input.getId() || (recording!=null && recording.isClientSilenced()))
                        throw new IOException("Watch mic unavailable");
                    for (int i=0; i<n && !sound; i++) sound = Math.abs((int)data[i]) > 80;
                    frames += n;
                    google.accept(data,n);
                    if (now() >= update) {
                        String preview = google.preview();
                        display("Miles  ·  Listening\n\n" + preview
                                + "\n\nHang up to send text");
                        update = now()+200;
                    }
                }
            } finally { mic.release(); }
            if (cancelled || !hangup.exists() || !sound || frames < 8000) return "";
            display("Finishing message…");
            String text = google.finish();
            return text;
        }
    }

    void start(String token) {
        File hangup = new File(activity.getFilesDir(),token+".hangup");
        new Thread(() -> {
            boolean sentToHelper = false;
            try {
                String text = listen(hangup);
                if (!cancelled && !text.isEmpty() && hangup.exists()) {
                    File temp = new File(activity.getFilesDir(), token+".tmp");
                    try {
                        try (FileOutputStream out = new FileOutputStream(temp)) {
                            out.write(("google\n"+text).getBytes(StandardCharsets.UTF_8));
                        }
                        sentToHelper = !cancelled && temp.renameTo(new File(activity.getFilesDir(),token+".text"));
                    } finally { temp.delete(); }
                }
            } catch (Exception | LinkageError e) {
                android.util.Log.e("MilesDictation","Speech recognition failed",e);
            }
            boolean done = sentToHelper;
            activity.runOnUiThread(() -> {
                if (!done) {
                    LocalLink.stop();
                    Toast.makeText(activity,"No message sent. Check watch audio and try again.",Toast.LENGTH_LONG).show();
                }
                activity.finish();
            });
        }, "watch-dictation").start();
    }
}
