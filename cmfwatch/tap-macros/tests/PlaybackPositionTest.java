package dev.local.macros;

import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;

/** Synthetic contacts only. Never reads the phone or injects input. */
public final class PlaybackPositionTest {
    static void event(DataOutputStream out, int type, int code, int value) throws Exception {
        out.writeLong(0); out.writeShort(type); out.writeShort(code); out.writeInt(value);
    }

    static int position(int... starts) throws Exception {
        File file = File.createTempFile("playback-position-", ".mac");
        try {
            try (DataOutputStream out = new DataOutputStream(new FileOutputStream(file))) {
                out.writeInt(Root.MAGIC);
                out.writeInt(starts.length * 5);
                for (int y : starts) {
                    event(out, 3, 54, y);
                    event(out, 1, 330, 1);
                    event(out, 0, 0, 0);
                    event(out, 1, 330, 0);
                    event(out, 0, 0, 0);
                }
            }
            return PlaybackPosition.choose(file, 2400, 108, 180, 288, 72);
        } finally {
            file.delete();
        }
    }

    public static void main(String[] args) throws Exception {
        if (position(900, 1860) != 108) throw new AssertionError("Moved a clear control");
        int y = position(175, 1870);
        if (y <= 175 + 72 || y + 288 + 72 >= 1870) throw new AssertionError("Covered a tap");
        if (position(200, 470, 740) <= 812) throw new AssertionError("Missed later contacts");
    }
}
