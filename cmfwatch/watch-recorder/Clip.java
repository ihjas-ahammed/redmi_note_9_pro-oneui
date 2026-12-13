package dev.local.watchrecorder;

import android.content.*;
import android.media.*;
import android.net.Uri;
import android.provider.MediaStore;
import java.io.*;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.*;

/** Mono AAC. Timestamps count only frames admitted by the pause control. */
final class Clip implements AutoCloseable {
    static final int RATE = 16000;
    private final MediaCodec encoder;
    private final MediaMuxer mux;
    private final File temp;
    private long samples;
    private int track = -1;
    private final MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();

    Clip(Context c) throws IOException {
        temp = File.createTempFile("CMF-", ".m4a", c.getCacheDir());
        MediaFormat format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, RATE, 1);
        format.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
        format.setInteger(MediaFormat.KEY_BIT_RATE, 48000);
        encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC);
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        encoder.start();
        mux = new MediaMuxer(temp.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
    }

    long millis() { return samples * 1000 / RATE; }

    void write(byte[] pcm, int size) throws IOException {
        int input = -1;
        for (int i = 0; input < 0 && i < 100; i++) {
            drain(false);
            input = encoder.dequeueInputBuffer(10000);
        }
        if (input < 0) throw new IOException("Encoder stalled");
        if (size > 0) encoder.getInputBuffer(input).put(pcm, 0, size);
        encoder.queueInputBuffer(input, 0, size, samples * 1000000 / RATE,
                size == 0 ? MediaCodec.BUFFER_FLAG_END_OF_STREAM : 0);
        samples += size / 2;
    }

    private void drain(boolean finish) throws IOException {
        for (int i = 0; i < 200; i++) {
            int slot = encoder.dequeueOutputBuffer(info, finish ? 10000 : 0);
            if (slot == MediaCodec.INFO_TRY_AGAIN_LATER) {
                if (finish) continue;
                return;
            }
            if (slot == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                track = mux.addTrack(encoder.getOutputFormat());
                mux.start();
            } else if (slot >= 0) {
                ByteBuffer data = encoder.getOutputBuffer(slot);
                if (info.size > 0 && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0)
                    mux.writeSampleData(track, data, info);
                encoder.releaseOutputBuffer(slot, false);
                if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) return;
            }
        }
        throw new IOException("Encoder did not finish");
    }

    Uri save(Context c) throws IOException {
        if (samples == 0) return null;
        write(null, 0);
        drain(true);
        mux.stop();
        ContentResolver resolver = c.getContentResolver();
        ContentValues v = new ContentValues();
        String stamp = new SimpleDateFormat("yyMMdd_HHmmss", Locale.US).format(new Date());
        v.put(MediaStore.Audio.Media.DISPLAY_NAME, "Watch " + stamp + ".m4a");
        v.put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4");
        v.put(MediaStore.Audio.Media.RELATIVE_PATH, "Recordings/Voice Recorder");
        v.put(MediaStore.Audio.Media.IS_PENDING, 1);
        Uri uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, v);
        if (uri == null) throw new IOException("Cannot create recording");
        try {
            try (FileInputStream in = new FileInputStream(temp); OutputStream out = resolver.openOutputStream(uri)) {
                in.transferTo(out);
            }
            v.clear();
            v.put(MediaStore.Audio.Media.IS_PENDING, 0);
            if (resolver.update(uri, v, null, null) != 1) throw new IOException("Cannot publish recording");
            return uri;
        } catch (Exception e) {
            resolver.delete(uri, null, null);
            throw e;
        }
    }

    public void close() {
        encoder.release();
        mux.release();
        temp.delete();
    }
}
