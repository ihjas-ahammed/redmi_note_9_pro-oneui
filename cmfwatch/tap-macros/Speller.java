package dev.local.macros;

import java.util.ArrayList;
import java.util.List;

/**
 * Typing with the crown. Turning changes the next character, clicking adds it. Letters come likeliest first, then
 * numbers, then symbols. Turning back from the first gives space, delete, send and leave.
 */
final class Speller {
    static final String SPACE = "space", DELETE = "delete", SEND = "send";
    enum Did { TYPED, SEND, LEAVE, NOTHING }

    /** Words for a row of keys. Set while text is dialled on the watch; the crown then only picks between words. */
    static volatile java.util.function.Function<String, List<String>> keypad;
    private static final long PICK = 12000; // after that a turn is you finding the dial pad, not picking a word
    private static volatile long used = -3600000;
    private static long now() { return System.nanoTime() / 1000000; }
    /** How long ago there was last something typed or a text box opened. */
    static long idle() { return now() - used; }

    private final boolean dialled = keypad != null;
    private List<String> reads = List.of(); // what the latest dial can mean, as whole texts
    private int read;
    private boolean glue; // the last thing done was deleting
    long until; // turning picks another word until then

    /** All letters for this start of a word, likeliest first; may hold a space. first: it is the first word of the text. */
    interface Guess { String order(String start, boolean first); }

    private final Guess words;
    private final String leave;
    private final StringBuilder text = new StringBuilder();
    private final List<String> ring = new ArrayList<>();
    private int at;
    private String undo; // the text before a double click
    private String before, picked; // the text before the latest click, and what that click chose
    boolean typed; // something was added or removed here, so the text is ours to send

    Speller(Guess words, String start, String leave) {
        this.words = words;
        this.leave = leave;
        text.append(start);
        used = now();
        offer();
    }

    /** A number dialled on the watch. SEND when it ends in #. */
    Did dial(String digits) {
        reads = Keypad.read(text.toString(), digits, glue, keypad == null ? d -> List.of(Keypad.presses(d)) : keypad);
        read = 0;
        glue = digits.replace("#", "").endsWith("*");
        used = now();
        until = used + PICK;
        undo = before = null;
        set(reads.get(0));
        typed = true;
        return digits.endsWith("#") ? Did.SEND : Did.TYPED;
    }
    private void set(String s) { text.setLength(0); text.append(s); offer(); }
    private boolean picking() { return reads.size() > 1 && now() < until; }

    String text() { return text.toString(); }
    /** Takes the latest double click back. */
    void restore() {
        if (undo == null) return;
        text.setLength(0);
        text.append(undo);
        undo = null;
        offer();
    }

    void clear() { reads = List.of(); glue = false; used = now(); text.setLength(0); typed = false; before = null; offer(); }

    /** A quick double click: takes back what its first click added, then the letter before it. False if there was none. */
    boolean back() {
        undo = text.toString();
        reads = List.of();
        glue = true;
        used = now();
        boolean deleted = before != null && DELETE.equals(picked);
        if (before != null && !deleted) { text.setLength(0); text.append(before); }
        boolean any = text.length() > 0 || (deleted && !before.isEmpty());
        if (text.length() > 0) { text.setLength(text.length() - 1); typed = true; }
        before = null;
        offer();
        return any;
    }

    private void offer() {
        String t = text.toString().toLowerCase(java.util.Locale.ROOT);
        int from = t.length();
        while (from > 0 && Character.isLetter(t.charAt(from - 1))) from--;
        String order = words.order(t.substring(from), t.substring(0, from).trim().isEmpty());
        if (from == t.length() && !t.isEmpty() && !t.endsWith(" ")) order = " " + order; // after a symbol or a number
        fill(order);
    }

    private void fill(String letters) {
        ring.clear();
        for (char c : letters.toCharArray()) ring.add(c == ' ' ? SPACE : String.valueOf(c));
        for (char c : "0123456789.,?!'".toCharArray()) ring.add(String.valueOf(c));
        ring.add(leave);
        ring.add(SEND);
        ring.add(DELETE);
        ring.add(SPACE); // always one step back, even when it is also the first offer
        at = 0;
    }

    /** Gboard's live suggestions for this text. Their next letter moves to the front, unless you already turned. */
    boolean hint(String forText, String[] suggestions) {
        if (dialled || at != 0 || !forText.equals(text.toString()) || text.length() == 0) return false;
        String t = text.toString().toLowerCase(java.util.Locale.ROOT), start = t.substring(t.lastIndexOf(' ') + 1);
        for (String s : suggestions) {
            String w = s.toLowerCase(java.util.Locale.ROOT);
            if (!w.startsWith(start) || !w.matches("[a-z]+")) continue;
            String next = w.length() == start.length() ? SPACE : String.valueOf(w.charAt(start.length()));
            if (next.equals(ring.get(0))) return false;
            int end = ring.indexOf("0"); // only letters move
            ring.subList(0, end).remove(next);
            ring.add(0, next);
            return true;
        }
        return false;
    }

    /** False when nothing changed. */
    boolean turn(int steps) {
        before = null;
        undo = null;
        if (!dialled) { at = Math.floorMod(at + steps, ring.size()); return true; }
        if (!picking()) return false;
        read = Math.floorMod(read + steps, reads.size());
        used = now();
        until = used + PICK;
        set(reads.get(read));
        return true;
    }

    Did click() {
        if (dialled) { until = 0; before = null; undo = null; return Did.NOTHING; } // you press the crown to get to the dial pad
        String c = ring.get(at);
        before = text.toString();
        undo = null;
        picked = c;
        if (c.equals(SEND)) return Did.SEND;
        if (c.equals(leave)) return Did.LEAVE;
        typed = true;
        if (c.equals(DELETE)) { if (text.length() > 0) text.setLength(text.length() - 1); }
        else if (c.equals(SPACE)) text.append(' ');
        else text.append(shape(c));
        offer();
        return Did.TYPED;
    }

    /** Capital at the start of a sentence, as a phone keyboard does. */
    private String shape(String c) {
        String t = text.toString().trim();
        boolean start = t.isEmpty() || (".?!".indexOf(t.charAt(t.length() - 1)) >= 0 && text.charAt(text.length() - 1) == ' ');
        return start ? c.toUpperCase(java.util.Locale.ROOT) : c;
    }

    /** What the watch shows: the end of the text with the offered character in brackets, such as "Hel[L]". */
    String line() {
        String c = ring.get(at), t = text.toString();
        if (dialled) return t.isEmpty() ? "Dial to type" : (t.length() > 18 ? "…" + t.substring(t.length() - 17) : t) + "_";
        if (t.length() > 16) t = "…" + t.substring(t.length() - 15);
        return t + "[" + (c.length() == 1 ? c.toUpperCase(java.util.Locale.ROOT) : c) + "]";
    }

    /** The words under it. what: where this goes; hold: what holding the crown does. */
    String help(String what, String hold) {
        if (!dialled) return what + " · click adds · " + hold;
        if (!picking()) return text.length() == 0 ? "4663 = good · 0 space · * deletes · # sends · " + what : "Dial the next word · # or " + hold;
        StringBuilder b = new StringBuilder("Turn: ");
        for (int i = 1; i < reads.size() && i < 5; i++) {
            String t = reads.get((read + i) % reads.size()).trim();
            b.append(i > 1 ? ", " : "").append(t.substring(t.lastIndexOf(' ') + 1));
        }
        return b.toString();
    }

    List<String> ring() { return ring; }
}
