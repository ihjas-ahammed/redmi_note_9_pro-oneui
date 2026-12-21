package qr;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.function.IntConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** One instance per JX402 1.0.0.73 log session. Feed only the log notify characteristic. */
public final class CrownDecoder {
    private static final Pattern KEY = Pattern.compile(
            "\\[\\d+\\]\\[os\\]\\[I\\]\\[84\\]: +0x([0-9a-fA-F]{1,8}) -?\\d+ on:-?\\d+\\s*");
    private final IntConsumer onKey;
    private final byte[] packet = new byte[512], line = new byte[128];
    private int count, length, used;
    private boolean discard;
    private final Runnable ack, end;

    public CrownDecoder(IntConsumer onKey) {
        this(onKey, () -> {}, () -> {});
    }

    CrownDecoder(IntConsumer onKey, Runnable ack, Runnable end) {
        this.onKey = onKey;
        this.ack = ack;
        this.end = end;
    }

    public void reset() {
        Arrays.fill(packet, (byte) 0);
        Arrays.fill(line, (byte) 0);
        count = length = used = 0;
        discard = false;
    }

    public void accept(byte[] notification) {
        for (byte b : notification) {
            packet[count++] = b;
            if (count == 5) {
                length = 5 + u16(3);
                if (packet[0] != 0x1d || packet[2] != (byte) 0x81 || length > packet.length)
                    throw invalid();
            }
            if (count == length) {
                int cmd = packet[1] & 255;
                if (cmd == 0xf0) {
                    if (length < 8 || packet[5] != 0 || u16(6) != length - 8) throw invalid();
                    for (int i = 8; i < length; i++) consume(packet[i]);
                } else if (cmd == 0xf1 && length == 5) {
                    reset();
                    end.run();
                } else if (cmd != 0x10 || length != 12 || packet[5] != 0x7f || u16(6) != 4) {
                    throw invalid();
                } else {
                    ack.run();
                }
                Arrays.fill(packet, (byte) 0);
                count = length = 0;
            }
        }
    }

    private int u16(int i) {
        return (packet[i] & 255) | ((packet[i + 1] & 255) << 8);
    }

    private IllegalArgumentException invalid() {
        reset();
        return new IllegalArgumentException("Unexpected CMF log frame. End this session.");
    }

    private void consume(byte b) {
        if (b != 0) {
            if (used == line.length) discard = true;
            if (!discard) line[used++] = b;
            return;
        }
        if (!discard) {
            Matcher m = KEY.matcher(new String(line, 0, used, StandardCharsets.US_ASCII));
            if (m.matches()) onKey.accept(Integer.parseUnsignedInt(m.group(1), 16));
        }
        Arrays.fill(line, (byte) 0);
        used = 0;
        discard = false;
    }
}
