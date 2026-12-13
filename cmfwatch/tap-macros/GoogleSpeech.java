package dev.local.macros;

import android.app.Activity;
import android.content.*;
import android.media.AudioFormat;
import android.net.*;
import android.os.*;
import android.speech.*;
import android.util.Log;
import java.io.*;
import java.util.concurrent.*;

/** Stream only the CMF audio selected by Dictation. Never block the microphone
 * on Google's network or accept an incomplete session as the final message. */
final class GoogleSpeech implements RecognitionListener, AutoCloseable {
    private static final ComponentName GOOGLE = new ComponentName("com.google.android.googlequicksearchbox",
            "com.google.android.voicesearch.serviceapi.GoogleRecognitionService");
    private final ArrayBlockingQueue<byte[]> queue = new ArrayBlockingQueue<>(64);
    private static final byte[] EOF = new byte[0];
    private volatile String preview = "";
    private volatile boolean cancelled;
    private final Activity activity;
    private final StringBuilder words = new StringBuilder();
    private final CountDownLatch done = new CountDownLatch(1);
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ServiceConnection binding = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder binder) { }
        @Override public void onServiceDisconnected(ComponentName name) { complete(""); }
    };
    private boolean bound;
    private SpeechRecognizer recognizer;
    private ParcelFileDescriptor[] pipe;
    private volatile boolean written;
    private volatile String result = "";

    GoogleSpeech(Activity activity) {
        this.activity = activity;
        if (online(activity)) main.post(this::start);
        else done.countDown();
    }

    static boolean online(Context context) {
        ConnectivityManager cm = context.getSystemService(ConnectivityManager.class);
        NetworkCapabilities net = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return net != null && net.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    String preview() { return done.getCount()==0 ? "" : preview; }

    void accept(short[] samples, int n) {
        if (cancelled || done.getCount()==0) return;
        byte[] pcm = new byte[n*2];
        for (int i=0; i<n; i++) {
            pcm[2*i] = (byte)samples[i];
            pcm[2*i+1] = (byte)(samples[i] >>> 8);
        }
        if (!queue.offer(pcm)) close();
    }

    private void writeAudio() {
        try (OutputStream out = new ParcelFileDescriptor.AutoCloseOutputStream(pipe[1])) {
            while (!cancelled) {
                byte[] chunk = queue.take();
                if (chunk == EOF) { written = true; return; }
                out.write(chunk);
            }
        } catch (Exception e) { main.post(() -> complete("")); }
    }

    // Called only by the capture thread. EOF makes the service finalize the last segment.
    String finish() throws InterruptedException {
        if (cancelled || !queue.offer(EOF)) return "";
        return done.await(3,TimeUnit.SECONDS) ? result : "";
    }

    @Override public void close() {
        cancelled = true;
        main.post(() -> complete(""));
    }

    private void start() {
        if (cancelled || activity.isFinishing() || !activity.hasWindowFocus()) { complete(""); return; }
        try {
            // Keep the speech service bound only for this foreground request.
            bound = activity.bindService(new Intent(RecognitionService.SERVICE_INTERFACE).setComponent(GOOGLE),
                    binding, Context.BIND_AUTO_CREATE | Context.BIND_INCLUDE_CAPABILITIES);
            if (!bound) { complete(""); return; }
            recognizer = SpeechRecognizer.createSpeechRecognizer(activity, GOOGLE);
            recognizer.setRecognitionListener(this);
            pipe = ParcelFileDescriptor.createPipe();
            Intent request = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
                    .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, pipe[0])
                    .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
                    .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, 16000)
                    .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                    .putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION, RecognizerIntent.EXTRA_AUDIO_SOURCE);
            recognizer.startListening(request);
            new Thread(this::writeAudio, "watch-speech-pipe").start();
        } catch (Exception e) { complete(""); }
    }

    private void complete(String text) {
        if (done.getCount()==0) return;
        if (written && !cancelled) result = text.trim();
        queue.clear();
        queue.offer(EOF);
        done.countDown();
        main.removeCallbacksAndMessages(null);
        if (recognizer != null) recognizer.destroy();
        if (bound) activity.unbindService(binding);
        if (pipe != null) for (ParcelFileDescriptor fd : pipe) {
            try { fd.close(); } catch (IOException ignored) {}
        }
    }

    @Override public void onSegmentResults(Bundle data) {
        var list = data.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (list != null && !list.isEmpty()) words.append(list.get(0)).append(' ');
        preview = words.toString().trim();
    }
    @Override public void onEndOfSegmentedSession() { complete(words.toString()); }
    @Override public void onResults(Bundle data) {
        if (words.length()==0) onSegmentResults(data);
        complete(words.toString());
    }
    @Override public void onError(int error) {
        Log.w("MilesDictation","Google speech unavailable, error " + error);
        complete("");
    }
    @Override public void onPartialResults(Bundle data) {
        var list = data.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (list != null && !list.isEmpty()) preview = (words.toString() + list.get(0)).trim();
    }
    @Override public void onReadyForSpeech(Bundle params) {}
    @Override public void onBeginningOfSpeech() {}
    @Override public void onEndOfSpeech() {}
    @Override public void onBufferReceived(byte[] samples) {}
    @Override public void onRmsChanged(float rms) {}
    @Override public void onEvent(int event, Bundle params) {}
}
