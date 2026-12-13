package dev.local.hotspot;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.AudioFormat;
import android.media.AudioTrack;

/** Short soft chimes synthesised in code (no sound files). ok = two rising notes, fail = one low note. */
final class Chime {
    static final int RATE = 22050;

    static void ok(Context c) { play(c, new double[]{784, 1175}, 0.11); }       // G5 -> D6
    static void fail(Context c) { play(c, new double[]{196}, 0.0); }            // G3

    private static void play(Context ctx, double[] notes, double gap) {
        AudioManager am = null;
        boolean viaWatch = false;
        int oldVol = -1;
        try {
            am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
            // the watch is a Bluetooth hands-free device: open a voice (SCO) link to it and play there
            try {
                // the watch's hands-free device can take a moment to show up after the call ends: look for up to 2 s
                for (int tries = 0; tries < 10 && !viaWatch; tries++) {
                    StringBuilder seen = new StringBuilder();
                    for (AudioDeviceInfo d : am.getAvailableCommunicationDevices()) {
                        seen.append(d.getType()).append(' ');
                        if (d.getType() == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) {
                            am.setMode(AudioManager.MODE_IN_COMMUNICATION);
                            viaWatch = am.setCommunicationDevice(d);
                            android.util.Log.w("Hotspot123", "chime via " + d.getProductName() + ": " + viaWatch + " (try " + tries + ")");
                            if (viaWatch) Thread.sleep(1500);   // SCO link takes a moment to come up
                            break;
                        }
                    }
                    if (!viaWatch) {
                        if (tries == 0 || tries == 9) android.util.Log.w("Hotspot123", "chime: devices " + seen);
                        Thread.sleep(200);
                    }
                }
            } catch (Throwable t) { android.util.Log.w("Hotspot123", "chime route: " + t); }
            if (!viaWatch) { android.util.Log.w("Hotspot123", "chime: no watch audio link, staying silent"); return; }
            double noteLen = 0.32;
            int per = (int) (RATE * noteLen), step = (int) (RATE * gap);
            int total = step * (notes.length - 1) + per;
            double[] mix = new double[total];
            for (int n = 0; n < notes.length; n++) {
                int off = n * step;
                for (int i = 0; i < per; i++) {
                    double t = i / (double) RATE;
                    double env = Math.min(1, i / (RATE * 0.006)) * Math.exp(-t * 11);   // quick soft attack, bell-like decay
                    double s = Math.sin(2 * Math.PI * notes[n] * t) + 0.25 * Math.sin(2 * Math.PI * notes[n] * 2 * t);
                    mix[off + i] += s * env;
                }
            }
            short[] pcm = new short[total];
            for (int i = 0; i < total; i++) pcm[i] = (short) Math.max(-32767, Math.min(32767, mix[i] * 4675));
            // the watch link plays at the call volume, which sits at full: drop it to 20 % for the chime, put it back after
            oldVol = am.getStreamVolume(AudioManager.STREAM_VOICE_CALL);
            int max = am.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL);
            am.setStreamVolume(AudioManager.STREAM_VOICE_CALL, Math.max(1, Math.round(max * 0.2f)), 0);
            android.util.Log.w("Hotspot123", "chime call volume " + oldVol + "/" + max + " -> " + am.getStreamVolume(AudioManager.STREAM_VOICE_CALL));
            AudioTrack tr = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder().setUsage((viaWatch ? AudioAttributes.USAGE_VOICE_COMMUNICATION : AudioAttributes.USAGE_MEDIA)).setContentType(viaWatch ? AudioAttributes.CONTENT_TYPE_SPEECH : AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(pcm.length * 2).setTransferMode(AudioTrack.MODE_STATIC).build();
            tr.write(pcm, 0, pcm.length);
            tr.play();
            Thread.sleep((long) (1000.0 * total / RATE) + 150);
            tr.release();
        } catch (Throwable t) { android.util.Log.w("Hotspot123", "chime: " + t); }
        finally {
            try { if (am != null && oldVol >= 0) am.setStreamVolume(AudioManager.STREAM_VOICE_CALL, oldVol, 0); } catch (Throwable t) { /* ignore */ }
            try { if (am != null) { am.clearCommunicationDevice(); am.setMode(AudioManager.MODE_NORMAL); } } catch (Throwable t) { /* ignore */ }
        }
    }
}
