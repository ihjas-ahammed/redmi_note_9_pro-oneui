package dev.local.macros;

import java.io.ByteArrayOutputStream;

/**
 * Packs a photo as the watch's normal picture: RGB565 in an LZ4 block. A photo hardly packs that way, so this gives up detail
 * where it is least seen: lines repeat, and pixels are taken from nearby when they are nearly the right colour. (The watch
 * can also unpack JPEG, but it restarted soon after showing one, twice on 27 Dec 2026.)
 */
final class PhotoPack {
    static final int ANY = -1; // a pixel nobody sees: whatever is shortest
    private static final int UP = 16, ASIDE = 12;

    /** Pixels are 0xRRGGBB (or ANY) in lines of w, each shown repeat times. About the highest quality under limit bytes. */
    static byte[] fit(int[] px, int w, int repeat, int limit) {
        int low = 0, high = 0; // slack in steps of a quarter of its size
        byte[] best = null;
        for (int at = 40, step = 8; best == null || low == 0 || high - low > 1; ) {
            byte[] b = pack(px, w, repeat, (int) Math.pow(2, at / 4.0));
            if (b.length > limit) low = at; else { high = at; best = b; }
            if (best == null) { at += step; if (at > 80) throw new IllegalStateException("The picture does not get small enough"); }
            else if (low == 0) { if (at <= 0) break; at = Math.max(0, at - step); }
            else at = (low + high) / 2;
        }
        return best;
    }

    /** slack: how far off a pixel's colour may be, squared. */
    static byte[] pack(int[] px, int w, int repeat, int slack) {
        int all = px.length, lines = all / w;
        int[] made = new int[all]; // what the watch will have, each line once
        ByteArrayOutputStream out = new ByteArrayOutputStream(1 << 16), kept = new ByteArrayOutputStream(); // literals waiting
        for (int y = 0; y < lines; y++) {
            for (int x = 0; x < w; ) {
                int at = y * w + x, longest = 0, from = 0, offset = 0;
                for (int up = 0; up <= UP && up <= y; up++) {
                    for (int d = up == 0 ? -8 : -ASIDE, last = up == 0 ? -1 : ASIDE; d <= last; d++) {
                        int most = w - Math.max(x, up == 0 ? 0 : x + d), back = at - up * w + d;
                        if (x + d < 0 || most <= longest) continue;
                        int n = 0;
                        while (n < most && near(made[back + n < at ? back + n : back + n % (at - back)], px[at + n], slack)) n++;
                        if (n > longest) { longest = n; from = back; offset = up * repeat * w - d; }
                    }
                }
                if (longest >= 3) {
                    for (int i = 0; i < longest; i++) made[at + i] = made[from + i];
                    write(out, kept, offset * 2, longest * 2);
                    x += longest;
                } else {
                    made[at] = px[at] == ANY ? 0 : shown(px[at]);
                    keep(kept, made[at]);
                    x++;
                }
            }
            int again = (repeat - 1) * w * 2;
            write(out, kept, w * 2, y < lines - 1 ? again : again - 12); // LZ4 wants the end written out
        }
        for (int i = all - 6; i < all; i++) keep(kept, made[i]);
        write(out, kept, 0, 0);
        return out.toByteArray();
    }

    private static boolean near(int c, int p, int slack) {
        if (p == ANY) return true;
        int r = (c >> 16 & 255) - (p >> 16 & 255), g = (c >> 8 & 255) - (p >> 8 & 255), b = (c & 255) - (p & 255);
        return 3 * r * r + 5 * g * g + 2 * b * b <= slack;
    }
    /** The colour RGB565 really shows. */
    private static int shown(int p) {
        int r = Math.min(31, (p >> 16 & 255) + 4 >> 3), g = Math.min(63, (p >> 8 & 255) + 2 >> 2), b = Math.min(31, (p & 255) + 4 >> 3);
        return r << 19 | g << 10 | b << 3;
    }
    private static void keep(ByteArrayOutputStream kept, int c) {
        int v = (c >> 19 & 31) << 11 | (c >> 10 & 63) << 5 | c >> 3 & 31;
        kept.write(v);
        kept.write(v >> 8);
    }

    /** One LZ4 step: the waiting literals, then a copy of length bytes from offset bytes back (0 at the end). */
    private static void write(ByteArrayOutputStream out, ByteArrayOutputStream kept, int offset, int length) {
        int l = kept.size(), m = length - 4;
        out.write(Math.min(l, 15) << 4 | (offset == 0 ? 0 : Math.min(m, 15)));
        more(out, l);
        out.write(kept.toByteArray(), 0, l);
        kept.reset();
        if (offset == 0) return;
        out.write(offset);
        out.write(offset >> 8);
        more(out, m);
    }
    private static void more(ByteArrayOutputStream out, int n) {
        if (n < 15) return;
        for (n -= 15; n >= 255; n -= 255) out.write(255);
        out.write(n);
    }
}
