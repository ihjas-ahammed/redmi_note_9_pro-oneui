package dev.local.macros;

import java.nio.*;

/** The photo watchface file: lengths, offsets and checksums the watch looks at. */
public class PhotoTest {
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    /** Plain LZ4, which must come out at exactly this length and keep LZ4's rule for the end. */
    private static byte[] unpack(byte[] in, int length) {
        byte[] out = new byte[length];
        int i = 0, o = 0, last = 0;
        while (true) {
            int t = in[i++] & 255, l = t >> 4, m = t & 15;
            if (l == 15) for (int b = 255; b == 255; l += b) b = in[i++] & 255;
            System.arraycopy(in, i, out, o, l);
            i += l;
            o += l;
            if (i == in.length) { check(o == length && l >= 5 && last <= length - 12, "end"); return out; }
            int back = in[i++] & 255 | (in[i++] & 255) << 8;
            if (m == 15) for (int b = 255; b == 255; m += b) b = in[i++] & 255;
            check(back > 0 && back <= o, "offset");
            last = o;
            for (m += 4; m > 0; m--, o++) out[o] = out[o - back];
        }
    }

    public static void main(String[] a) {
        byte[] big = new byte[50000], small = new byte[9000];
        java.util.Arrays.fill(big, (byte) 7);
        java.util.Arrays.fill(small, (byte) 9);
        byte[] f = PhotoBin.face(big, small, "Photo");
        ByteBuffer b = ByteBuffer.wrap(f).order(ByteOrder.LITTLE_ENDIAN);
        int tree = 3 + b.getShort(37), end = f.length - 36;
        check(java.util.Arrays.equals(java.util.Arrays.copyOf(f, 36), java.util.Arrays.copyOfRange(f, end, f.length)), "footer");
        check(b.getInt(24) == end && 36 + tree + b.getInt(28) == end, "lengths");
        check(b.getInt(0) == PhotoBin.crc(java.util.Arrays.copyOfRange(f, 4, 36 + tree)) && b.getInt(32) == PhotoBin.crc(java.util.Arrays.copyOfRange(f, 36 + tree, end)), "checksums");
        int at = 36 + tree;
        check(b.getInt(at) == (4 | 466 << 10 | 466 << 21) && b.getInt(at + 4) == big.length && f[at + 8] == 7, "picture");
        at += 8 + big.length;
        check(b.getInt(at) == (4 | 270 << 10 | 270 << 21) && f[at + 8] == 9 && at + 8 + small.length == end, "preview");
        java.util.Random r = new java.util.Random(5);
        int[] px = new int[466 * 233];
        for (int k = 0; k < px.length; k++) { int x = k % 466, y = k / 466; px[k] = x < 60 && y < 40 ? PhotoPack.ANY : (x / 2 & 255) << 16 | (y & 255) << 8 | (x * y / 90 + r.nextInt(40)) & 255; }
        for (int limit : new int[]{60000, 20000}) {
            byte[] packed = PhotoPack.fit(px, 466, 2, limit), out = unpack(packed, 466 * 466 * 2);
            check(packed.length <= limit, "size " + packed.length);
            for (int y = 0; y < 466; y += 2) check(java.util.Arrays.equals(java.util.Arrays.copyOfRange(out, y * 932, y * 932 + 932), java.util.Arrays.copyOfRange(out, y * 932 + 932, y * 932 + 1864)), "lines come in pairs");
        }
        px = java.util.Arrays.copyOf(px, 270 * 90);
        check(unpack(PhotoPack.fit(px, 270, 3, 6000), 270 * 270 * 2).length == 145800, "preview size");
        int[] flat = new int[466 * 233];
        check(PhotoPack.fit(flat, 466, 2, 20000).length < 4000, "one colour");
        unpack(PhotoPack.fit(flat, 466, 2, 20000), 466 * 466 * 2);
        System.out.println("Photo tests passed");
    }
}
