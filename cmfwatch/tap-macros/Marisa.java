package dev.local.macros;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.function.Consumer;

/** Lists the keys of a marisa-trie (github.com/s-yata/marisa-trie, 64-bit layout). Gboard keeps learned words in one. */
final class Marisa {
    private static final byte[] MAGIC = "We love Marisa.\0".getBytes(java.nio.charset.StandardCharsets.US_ASCII);

    private static final class Bits {
        final long[] unit; final int size; final int[] ones, zeros, rank;
        Bits(ByteBuffer b) {
            unit = new long[vector(b, 8)];
            ByteBuffer v = last;
            for (int i = 0; i < unit.length; i++) unit[i] = v.getLong();
            size = b.getInt();
            int n = b.getInt();
            vector(b, 1); vector(b, 1); vector(b, 1); // rank and select tables, rebuilt here
            if (size < 0 || size > unit.length * 64L || n < 0 || n > size) throw new IllegalArgumentException("bits");
            ones = new int[n]; zeros = new int[size - n]; rank = new int[size + 1];
            for (int i = 0, o = 0, z = 0; i < size; i++) {
                rank[i] = o;
                if (get(i)) ones[o++] = i; else zeros[z++] = i;
                rank[i + 1] = o;
            }
        }
        boolean get(int i) { return (unit[i >> 6] >>> (i & 63) & 1) != 0; }
    }

    private static ByteBuffer last; // data of the vector read last; single threaded use

    /** Steps over one vector and returns how many items of this width it holds. */
    private static int vector(ByteBuffer b, int width) {
        long bytes = b.getLong();
        if (bytes < 0 || bytes > b.remaining() || bytes % width != 0) throw new IllegalArgumentException("vector");
        last = b.slice().order(ByteOrder.LITTLE_ENDIAN);
        last.limit((int) bytes);
        b.position(b.position() + (int) ((bytes + 7) / 8 * 8));
        return (int) (bytes / width);
    }
    private static byte[] bytes(ByteBuffer b) { byte[] a = new byte[vector(b, 1)]; last.get(a); return a; }

    private final Bits louds, terminal, link, tailEnd;
    private final byte[] base, tail;
    private final long[] extra;
    private final int extraBits, extraMask;
    private final Marisa next;
    private final int firstLevel;

    private Marisa(ByteBuffer b) {
        louds = new Bits(b); terminal = new Bits(b); link = new Bits(b);
        base = bytes(b);
        extra = new long[vector(b, 8)];
        for (int i = 0; i < extra.length; i++) extra[i] = last.getLong();
        extraBits = b.getInt(); extraMask = b.getInt(); b.getLong();
        tail = bytes(b);
        tailEnd = new Bits(b);
        next = link.ones.length != 0 && tail.length == 0 ? new Marisa(b) : null;
        vector(b, 1); // lookup cache
        firstLevel = b.getInt();
        b.getInt();
    }

    /** Finds the trie inside a file and passes every key to the consumer. */
    static void keys(byte[] file, Consumer<byte[]> out) {
        int at = -1;
        for (int i = 0; at < 0 && i + MAGIC.length <= file.length; i++) {
            int k = 0;
            while (k < MAGIC.length && file[i + k] == MAGIC[k]) k++;
            if (k == MAGIC.length) at = i;
        }
        if (at < 0) throw new IllegalArgumentException("no trie");
        ByteBuffer b = ByteBuffer.wrap(file, at + MAGIC.length, file.length - at - MAGIC.length).slice().order(ByteOrder.LITTLE_ENDIAN);
        new Marisa(b).walk(0, new byte[0], out, 0);
    }

    private void walk(int node, byte[] key, Consumer<byte[]> out, int depth) {
        if (terminal.get(node)) out.accept(key);
        if (depth > 400) return;
        int pos = louds.zeros[node] + 1, child = pos - node - 1;
        for (; pos < louds.size && louds.get(pos); pos++, child++) {
            ByteArrayOutputStream k = new ByteArrayOutputStream();
            k.write(key, 0, key.length);
            label(child, k);
            walk(child, k.toByteArray(), out, depth + 1);
        }
    }

    private void label(int node, ByteArrayOutputStream k) {
        if (!link.get(node)) { k.write(base[node]); return; }
        int to = (base[node] & 255) | extra(link.rank[node]) << 8;
        if (next != null) next.climb(to, k);
        else if (tailEnd.size == 0) while (tail[to] != 0) k.write(tail[to++]);
        else do k.write(tail[to]); while (!tailEnd.get(to++));
    }

    /** Lower levels hold their strings backwards, so going up to the root reads them forwards. */
    private void climb(int node, ByteArrayOutputStream k) {
        while (true) {
            label(node, k);
            if (node <= firstLevel) return;
            node = louds.ones[node] - node - 1;
        }
    }

    private int extra(int i) {
        if (extraBits == 0) return 0;
        long pos = (long) i * extraBits;
        int u = (int) (pos >> 6), off = (int) (pos & 63);
        long v = extra[u] >>> off;
        if (off + extraBits > 64) v |= extra[u + 1] << (64 - off);
        return (int) v & extraMask;
    }
}
