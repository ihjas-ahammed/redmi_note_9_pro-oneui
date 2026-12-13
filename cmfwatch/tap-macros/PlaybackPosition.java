package dev.local.macros;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

/** Keep the playback controls away from gesture starts. Android chooses the
 * receiving window on touch-down, even for swipes that later cross the pill. */
final class PlaybackPosition {
    static int choose(File file, int height, int top, int bottom, int band, int margin)
            throws IOException {
        int max = height - bottom - band;
        if (max <= top) return top;
        // Difference array: each finger-down rules out a range of pill positions.
        int[] hits = new int[max + 2];
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(file)))) {
            if (in.readInt() != Root.MAGIC) throw new IOException("Invalid macro");
            int count = in.readInt();
            int y = -1;
            boolean pressed = false;
            for (int i = 0; i < count; i++) {
                in.readLong();
                int type = in.readUnsignedShort(), code = in.readUnsignedShort(), value = in.readInt();
                if (type == Root.EV_ABS && code == 54) y = value;
                if (type == Root.EV_KEY && code == Root.BTN_TOUCH && value == 1) pressed = true;
                if (type == Root.EV_SYN && code == 0 && pressed) {
                    pressed = false;
                    if (y < 0 || y >= height) continue;
                    int lo = Math.max(top, y - band - margin);
                    int hi = Math.min(max, y + margin);
                    if (lo <= hi) {
                        hits[lo]++;
                        hits[hi + 1]--;
                    }
                }
            }
        }
        int best = top, min = Integer.MAX_VALUE, overlaps = 0;
        for (int pos = top; pos <= max; pos++) {
            overlaps += hits[pos];
            if (overlaps < min) {
                min = overlaps;
                best = pos;
                if (min == 0) break;
            }
        }
        return best;
    }
}
