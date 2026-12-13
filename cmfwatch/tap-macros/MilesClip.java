package dev.local.macros;

import android.media.*;
import java.io.*;
import java.nio.ByteBuffer;

/** Mono 16 kHz speech from the watch mic. Opus in Ogg (WhatsApp's voice format),
 * or AAC in MP4 if this phone lacks an Opus encoder. */
final class MilesClip implements AutoCloseable {
    static final int RATE = 16000;
    final String extension;
    private final MediaCodec encoder;
    private final MediaMuxer mux;
    private long samples;
    private int track = -1;
    private boolean started;
    private final MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();

    MilesClip(File base) throws IOException {
        MediaCodec codec = null;
        String ext = "ogg";
        MediaFormat format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_OPUS, RATE, 1);
        format.setInteger(MediaFormat.KEY_BIT_RATE, 24000);
        try {
            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_OPUS);
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        } catch (Exception e) {
            if (codec != null) codec.release();
            ext = "m4a";
            format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, RATE, 1);
            format.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
            format.setInteger(MediaFormat.KEY_BIT_RATE, 48000);
            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC);
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        }
        extension = ext;
        encoder = codec;
        encoder.start();
        mux = new MediaMuxer(file(base).getAbsolutePath(), ext.equals("ogg")
                ? MediaMuxer.OutputFormat.MUXER_OUTPUT_OGG : MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
    }

    File file(File base) { return new File(base + "." + extension); }
    long millis() { return samples * 1000 / RATE; }

    /** PCM 16-bit mono. A null buffer ends the stream. */
    void write(short[] pcm, int count) throws IOException {
        int offset = 0;
        do {
            int input = -1;
            for (int i = 0; input < 0 && i < 100; i++) {
                drain(false);
                input = encoder.dequeueInputBuffer(10000);
            }
            if (input < 0) throw new IOException("Encoder stalled");
            ByteBuffer in = encoder.getInputBuffer(input);
            int n = pcm == null ? 0 : Math.min(count - offset, in.remaining() / 2);
            for (int i = 0; i < n; i++) in.putShort(pcm[offset + i]);
            encoder.queueInputBuffer(input, 0, n * 2, samples * 1000000 / RATE,
                    pcm == null ? MediaCodec.BUFFER_FLAG_END_OF_STREAM : 0);
            samples += n;
            offset += n;
        } while (pcm != null && offset < count);
    }

    private void drain(boolean finish) throws IOException {
        for (int i = 0; i < 400; i++) {
            int slot = encoder.dequeueOutputBuffer(info, finish ? 10000 : 0);
            if (slot == MediaCodec.INFO_TRY_AGAIN_LATER) {
                if (finish) continue;
                return;
            }
            if (slot == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                track = mux.addTrack(encoder.getOutputFormat());
                mux.start();
                started = true;
            } else if (slot >= 0) {
                ByteBuffer data = encoder.getOutputBuffer(slot);
                if (started && info.size > 0 && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0)
                    mux.writeSampleData(track, data, info);
                encoder.releaseOutputBuffer(slot, false);
                if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) return;
            }
        }
        throw new IOException("Encoder did not finish");
    }

    /** Flush and close the file. */
    void finish() throws IOException {
        write(null, 0);
        drain(true);
        if (!started) throw new IOException("No audio encoded");
        mux.stop();
    }

    @Override public void close() {
        encoder.release();
        try { mux.release(); } catch (IllegalStateException ignored) {}
    }
}
