package dev.local.macros;

import android.graphics.Bitmap;
import java.io.ByteArrayOutputStream;
import java.nio.*;
import java.nio.charset.StandardCharsets;

/** Builds a watchface that is one full-screen picture and its preview, both packed by PhotoPack. Layout as in tools/cmfface.py. */
final class PhotoBin {
    static final int SIDE = 466, THUMB = 270, BIG = 15_500, SMALL = 2_000; // the watch takes 3 to 4 KB a second

    static byte[] build(Bitmap square, String name) {
        return face(pack(square, SIDE, 2, BIG, PhotoPack.ANY), pack(square, THUMB, 3, SMALL, 0), name);
    }
    /** The screen is round, so the corners get no bytes. */
    private static byte[] pack(Bitmap square, int side, int repeat, int limit, int corner) {
        int lines = side / repeat;
        int[] px = new int[side * lines];
        Bitmap.createScaledBitmap(square, side, lines, true).getPixels(px, 0, side, 0, 0, side, lines);
        for (int i = 0; i < px.length; i++) {
            double x = i % side + .5 - side / 2.0, y = (i / side + .5) * repeat - side / 2.0, r = side / 2.0 + 1;
            px[i] = x * x + y * y > r * r ? corner : px[i] & 0xffffff;
        }
        return PhotoPack.fit(px, side, repeat, limit);
    }

    static byte[] face(byte[] big, byte[] small, String name) {
        byte[] title = name.getBytes(StandardCharsets.US_ASCII);
        byte[] first = picture(big, SIDE), second = picture(small, THUMB);
        byte[] tree = null;
        for (int length = 0, i = 0; i < 2; i++) { // the second time with the real length
            byte[] show = tag(0x01, join(shorts(0, 0, SIDE, SIDE), new byte[10], ref(36 + length, first.length)));
            byte[] look = tag(0x28, tag(0x08, join(new byte[5], ref(36 + length + first.length, second.length))));
            tree = tag(0x20, tag(0x21, join(tag(0x86, java.util.Arrays.copyOf(title, 64)), look, tag(0x30, show))));
            length = tree.length;
        }
        byte[] pictures = join(first, second);
        ByteBuffer head = ByteBuffer.allocate(36).order(ByteOrder.LITTLE_ENDIAN);
        head.putInt(4, 1);
        head.position(8);
        head.put(title, 0, Math.min(15, title.length));
        head.put(23, (byte) 0x0a);
        head.putInt(24, tree.length + pictures.length + 36).putInt(28, pictures.length).putInt(32, crc(pictures));
        head.putInt(0, crc(join(java.util.Arrays.copyOfRange(head.array(), 4, 36), tree)));
        return join(head.array(), tree, pictures, head.array());
    }
    private static byte[] picture(byte[] packed, int side) {
        return join(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt(4 | side << 10 | side << 21).putInt(packed.length).array(), packed);
    }
    private static byte[] ref(int at, int size) {
        return ByteBuffer.allocate(9).order(ByteOrder.LITTLE_ENDIAN).put((byte) 0x61).putShort((short) 1).putInt(at).putShort((short) Math.min(size, 0xffff)).array();
    }
    private static byte[] tag(int t, byte[] body) {
        return join(new byte[]{(byte) t, (byte) body.length, (byte) (body.length >> 8)}, body);
    }
    private static byte[] shorts(int... v) {
        ByteBuffer b = ByteBuffer.allocate(2 * v.length).order(ByteOrder.LITTLE_ENDIAN);
        for (int x : v) b.putShort((short) x);
        return b.array();
    }
    private static byte[] join(byte[]... parts) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (byte[] p : parts) o.write(p, 0, p.length);
        return o.toByteArray();
    }
    /** CRC-32 starting at 0 and without the final flip. */
    static int crc(byte[] d) {
        int c = 0;
        for (byte x : d) { c ^= x & 255; for (int i = 0; i < 8; i++) c = c >>> 1 ^ (0xEDB88320 & -(c & 1)); }
        return c;
    }
}
