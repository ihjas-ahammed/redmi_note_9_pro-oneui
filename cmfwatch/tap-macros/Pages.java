package dev.local.macros;

import java.util.*;

/**
 * The book as one long run of lines, joined over the page ends, three of them on a card. Each step brings the next
 * three. Pages are numbered from the one that was opened, which is 0.
 */
final class Pages {
    static final int SHOWN = Lines.SHOWN;
    private final List<String> lines = new ArrayList<>();
    private final List<Integer> page = new ArrayList<>(); // the page each line is from
    private final Map<Integer, String> texts = new HashMap<>();
    int top, first, last;

    /** line: the first one on the card when this page was last read, or 0. */
    Pages(String text, int line) {
        put(0, text, 0);
        top = Math.max(0, Math.min(line, lines.size() - 1));
    }

    private int put(int at, String text, int number) {
        List<String> add = Lines.wrap(text);
        if (add.isEmpty()) add = Collections.singletonList("[no words on this page]");
        lines.addAll(at, add);
        page.addAll(at, Collections.nCopies(add.size(), number));
        texts.putIfAbsent(number, text);
        return add.size();
    }

    /** The next page. A sentence that runs over the page end is wrapped on, not broken off. */
    void append(String text) {
        int end = lines.size() - 1;
        String tail = lines.get(end);
        texts.put(++last, text);
        if (!text.trim().isEmpty() && end >= 2 && page.get(end - 2) == last - 1 && !tail.matches(".*[.!?:\\]][\"')]*")) {
            lines.remove(end);
            page.remove(end);
            text = tail + " " + text;
        }
        put(lines.size(), text, last);
    }

    void prepend(String text) { top += put(0, text, --first); }

    int below() { return lines.size() - SHOWN - top; }
    int above() { return top; }

    /** One card on or back. Returns how many lines it went. Near an end, load the next page first. */
    int move(boolean on) {
        int d = on ? Math.min(SHOWN, lines.size() - 1 - top) : -Math.min(SHOWN, top);
        if (on && below() <= 0) d = 0;
        top += d;
        return d;
    }
    /** Whether a whole card is loaded in that direction. */
    boolean ready(boolean on) { return on ? below() >= SHOWN : above() >= SHOWN; }

    int here() { return page.get(top); }
    boolean shows(int number) {
        for (int i = top; i < Math.min(lines.size(), top + SHOWN); i++) if (page.get(i) == number) return true;
        return false;
    }
    String text() { return String.join(" ", lines.subList(top, Math.min(lines.size(), top + SHOWN))); }

    /** What to remember: which page the card starts on, and how far down. */
    String mark() { return texts.get(here()).hashCode() + ":" + (top - page.indexOf(here())); }
    static int marked(String text, String mark) {
        String[] m = mark.split(":");
        return m.length == 2 && m[0].equals(Integer.toString(text.hashCode())) ? Integer.parseInt(m[1]) : 0;
    }

    /**
     * One flick of the crown sends several steps, often within a quarter second, and each would skip a card unread.
     * So a flick counts once, and a steady spin moves on about once a second.
     */
    static final class Pace {
        static final long FLICK = 450, LEAST = 700, SPIN = 1100;
        private long last = -100000, moved = -100000;
        private boolean forward;

        boolean turn(boolean on, long now) {
            boolean back = on != forward;
            long quiet = now - last, since = now - moved;
            last = now;
            if (!(back ? since >= 300 : since >= SPIN || (quiet >= FLICK && since >= LEAST))) return false;
            forward = on;
            moved = now;
            return true;
        }
    }

    /** Whether every word typed begins a word of the title. */
    static boolean matches(String title, String typed) {
        String t = " " + title.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{M}\\p{N}']+", " ");
        for (String w : typed.toLowerCase(Locale.ROOT).trim().split("\\s+")) if (!t.contains(" " + w)) return false;
        return true;
    }
}
