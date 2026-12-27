package dev.local.macros;

import android.content.Context;
import android.media.*;
import dev.local.watchrecorder.Mute;

/**
 * Runs in the root helper beside another app's recording, only to notice Mute on the watch: the watch then sends
 * pure silence. Nothing is kept. Root may listen while an app records; if Android silences it anyway, it says so.
 */
final class WatchMic {
    static final int UNKNOWN = -1, OPEN = 0, MUTED = 1;
    private volatile int state = UNKNOWN;
    private volatile boolean stopped;
    volatile String problem = "";

    int state() { return state; }
    void stop() { stopped = true; }

    /** watch false is a test with the phone's own microphone. */
    void start(Context c, boolean watch) {
        Thread t = new Thread(() -> {
            AudioRecord mic = null;
            try {
                AudioManager audio = c.getSystemService(AudioManager.class);
                AudioDeviceInfo input = null;
                for (AudioDeviceInfo d : audio.getDevices(AudioManager.GET_DEVICES_INPUTS))
                    if (d.getType() == (watch ? AudioDeviceInfo.TYPE_BLUETOOTH_SCO : AudioDeviceInfo.TYPE_BUILTIN_MIC)) { input = d; break; }
                if (input == null) throw new java.io.IOException("no input");
                mic = new AudioRecord.Builder().setContext(c).setAudioSource(MediaRecorder.AudioSource.MIC)
                        .setAudioFormat(new AudioFormat.Builder().setSampleRate(16000).setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()).setBufferSizeInBytes(16000).build();
                mic.setPreferredDevice(input);
                mic.startRecording();
                Mute gate = new Mute();
                byte[] b = new byte[1600];
                while (!stopped) {
                    int n = mic.read(b, 0, b.length);
                    if (n <= 0) throw new java.io.IOException("read " + n);
                    AudioRecordingConfiguration now = mic.getActiveRecordingConfiguration();
                    if (now != null && now.isClientSilenced()) { state = UNKNOWN; problem = "silenced"; continue; }
                    gate.accept(b, n);
                    state = gate.paused() ? MUTED : OPEN;
                }
            } catch (Exception e) { problem = String.valueOf(e); state = UNKNOWN; }
            finally { if (mic != null) mic.release(); }
        }, "watch-mic");
        t.setDaemon(true);
        t.start();
    }
}
