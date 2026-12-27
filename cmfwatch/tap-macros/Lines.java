package dev.local.macros;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Breaks text the way the watch's message popup shows it. From firmware 1.0.0.73: the text sits in a box of 394 by
 * 138 pixels, the font (sans32) has lines of 43, so three lines fit and the rest is cut off without a sign. This only
 * measures how much fits, for a clearly narrower box. The watch breaks the lines itself: breaks sent from here came out
 * misaligned. Text that takes three lines in a narrow box never takes more in a wider one.
 */
final class Lines {
    static final int SHOWN = 3, WIDTH = 340, TITLE = 410;
    private static final int WIDE = 32;                // letters not in the table: Chinese and the like, and empty boxes
    private static final int BYTES = 126 / SHOWN - 1;  // reCMF passes on 128 bytes, which only matters for other scripts
    private static final byte[][] table = new byte[3][];
    private static final int[] from = new int[3];

    static synchronized void load(InputStream in) throws IOException {
        if (table[0] != null) { in.close(); return; }
        try (DataInputStream d = new DataInputStream(in)) {
            for (int i = 0; i < table.length; i++) { from[i] = d.readUnsignedShort(); byte[] w = new byte[d.readUnsignedShort()]; d.readFully(w); table[i] = w; }
        }
    }

    static void load(android.content.Context c) {
        try { load(c.getResources().openRawResource(c.getResources().getIdentifier("watchfont", "raw", c.getPackageName()))); }
        catch (IOException e) { throw new IllegalStateException(e); }
    }

    static int width(String s) {
        int w = 0;
        for (int i = 0; i < s.length(); i = s.offsetByCodePoints(i, 1)) {
            int c = s.codePointAt(i), one = WIDE;
            for (int t = 0; t < table.length; t++) if (table[t] != null && c >= from[t] && c < from[t] + table[t].length && table[t][c - from[t]] != 0) one = table[t][c - from[t]] & 255;
            w += one;
        }
        return w;
    }
    private static boolean fits(String s) { return width(s) <= WIDTH && s.getBytes(StandardCharsets.UTF_8).length <= BYTES; }

    /** Plain quotes and dashes: the watch draws the curly ones as wide as a Chinese letter. */
    static String plain(String s) {
        return s.replaceAll("[\u2018\u2019]", "'").replaceAll("[\u201C\u201D]", "\"").replaceAll("[\u2010-\u2015]", "-")
                .replace("\u2026", "...").replaceAll("[\u00AD\u200B-\u200F\uFEFF\uFFFC]", "").replaceAll("[\\s\u00A0]+", " ").trim();
    }

    static List<String> wrap(String text) {
        String t = plain(text);
        List<String> out = new ArrayList<>();
        String line = "";
        for (String word : t.isEmpty() ? new String[0] : t.split(" ")) {
            if (!line.isEmpty() && fits(line + " " + word)) { line += " " + word; continue; }
            if (!line.isEmpty()) out.add(line);
            while (!fits(word)) { // one very long word
                int end = word.offsetByCodePoints(0, 1);
                for (int n; end < word.length() && fits(word.substring(0, n = word.offsetByCodePoints(end, 1))); ) end = n;
                if (end >= word.length()) break;
                out.add(word.substring(0, end));
                word = word.substring(end);
            }
            line = word;
        }
        if (!line.isEmpty()) out.add(line);
        return out;
    }

    /** For everything but books: three lines, with dots when there is more, so a cut can be seen. */
    static String fit(String text) {
        List<String> all = wrap(text);
        if (all.size() <= SHOWN) return String.join(" ", all);
        String last = all.get(SHOWN - 1);
        while (!last.isEmpty() && !fits(last + "...")) last = last.substring(0, last.offsetByCodePoints(last.length(), -1));
        return String.join(" ", all.subList(0, SHOWN - 1)) + " " + last + "...";
    }

    static String fitTitle(String text) {
        String t = plain(text);
        if (width(t) <= TITLE) return t;
        while (!t.isEmpty() && width(t + "...") > TITLE) t = t.substring(0, t.offsetByCodePoints(t.length(), -1));
        return t.trim() + "...";
    }
}
