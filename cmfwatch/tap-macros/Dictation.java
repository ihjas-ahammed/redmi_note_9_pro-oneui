package dev.local.macros;

import android.app.Activity;
import android.content.Context;
import android.media.*;
import android.os.SystemClock;
import android.widget.*;
import com.k2fsa.sherpa.onnx.*;
import dev.local.watchrecorder.LocalLink;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Arrays;
import java.util.concurrent.*;

/** Streaming English dictation in the foreground activity. Audio stays in memory. */
final class Dictation {
    private final Activity activity;
    private final TextView label;
    private volatile boolean cancelled;
    private String provider = "local";

    Dictation(Activity activity, TextView label) {
        this.activity = activity;
        this.label = label;
    }

    static final class English implements AutoCloseable {
        private final OnlineRecognizer decoder;
        private final OnlineStream stream;

        English(Context context) {
            OnlineRecognizerConfig config = new OnlineRecognizerConfig();
            OnlineModelConfig model = config.getModelConfig();
            model.getTransducer().setEncoder("encoder.onnx");
            model.getTransducer().setDecoder("decoder.onnx");
            model.getTransducer().setJoiner("joiner.onnx");
            model.setTokens("tokens.txt");
            model.setNumThreads(2);
            config.setEnableEndpoint(false);
            decoder = new OnlineRecognizer(context.getAssets(), config);
            stream = decoder.createStream("");
            // A short silent lead-in preserves initial words on abrupt starts.
            accept(new short[13600],13600);
        }

        void accept(short[] pcm, int count) {
            float[] samples = new float[count];
            for (int i=0; i<count; i++) samples[i] = pcm[i] / 32768f;
            stream.acceptWaveform(samples, 16000);
            while (decoder.isReady(stream)) decoder.decode(stream);
        }

        String text() {
            return decoder.getResult(stream).getText().trim().toLowerCase(Locale.US);
        }

        String finish() {
            accept(new short[9600], 9600);
            stream.inputFinished();
            while (decoder.isReady(stream)) decoder.decode(stream);
            return text();
        }

        @Override public void close() {
            stream.release();
            decoder.release();
        }
    }

    void cancel() { cancelled = true; }
    private static long now() { return SystemClock.elapsedRealtime(); }

    private void display(String text) { activity.runOnUiThread(() -> label.setText(text)); }

    // Start capture immediately. Model loading can take several seconds, so feed
    // the offline decoder independently and keep Google's stream in real time.
    private static final class Local implements AutoCloseable {
        private final ArrayBlockingQueue<short[]> queue = new ArrayBlockingQueue<>(256);
        private final CompletableFuture<String> result = new CompletableFuture<>();
        private static final short[] EOF = new short[0];
        private volatile String preview = "";

        Local(Context context) {
            new Thread(() -> {
                try (English english = new English(context)) {
                    long next = 0;
                    while (!result.isDone()) {
                        short[] samples = queue.take();
                        if (samples == EOF) {
                            result.complete(english.finish());
                            break;
                        }
                        english.accept(samples,samples.length);
                        if (now()>=next) {
                            preview = english.text();
                            next = now()+200;
                        }
                    }
                } catch (Exception | LinkageError e) {
                    result.complete("");
                    android.util.Log.e("MilesDictation","Local recognizer unavailable",e);
                }
            }, "miles-local").start();
        }

        void accept(short[] data, int count) {
            if (!result.isDone() && !queue.offer(Arrays.copyOf(data,count))) close();
        }

        void finish() { if (!queue.offer(EOF)) close(); }
        @Override public void close() {
            result.complete("");
            queue.clear();
            queue.offer(EOF);
        }
    }

    private String listen(File hangup) throws Exception {
        try (Local local = new Local(activity.getApplicationContext())) {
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
                        local.accept(data,n);
                        if (now() >= update) {
                            String preview = google.preview();
                            display("Miles  ·  Listening\n\n" + (preview.isEmpty() ? local.preview : preview)
                                    + "\n\nHang up to send text");
                            update = now()+200;
                        }
                    }
                } finally { mic.release(); }
                if (cancelled || !hangup.exists() || !sound || frames < 8000) return "";
                display("Finishing message…");
                local.finish();
                String text = google.finish();
                if (!text.isEmpty()) {
                    provider = "google";
                    return text;
                }
                display("Miles  ·  Local speech");
                return local.result.get(6,TimeUnit.SECONDS);
            }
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
                            out.write((provider+"\n"+text).getBytes(StandardCharsets.UTF_8));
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
