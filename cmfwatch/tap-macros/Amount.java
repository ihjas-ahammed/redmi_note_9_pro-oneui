package dev.local.macros;

import java.util.ArrayList;
import java.util.List;

/** Money, dialled on the watch or typed with the crown: turning changes the digit in [ ], a click adds it. One turn back from the first is next, then delete. */
final class Amount {
    private static final String NEXT = "next", DELETE = "delete";
    private final List<String> ring = new ArrayList<>();
    private String text = "", before, undo; // before: ahead of the latest click; undo: ahead of a double click
    private int at;
    final boolean dialled = Speller.keypad != null; // then you press the crown only to get to the dial pad

    Amount() { offer(); }

    String text() { return text.endsWith(".") ? text.substring(0, text.length() - 1) : text; }
    boolean valid() { return !text().isEmpty() && Double.parseDouble(text()) > 0; }

    private void offer() {
        ring.clear();
        at = 0;
        int dot = text.indexOf('.');
        boolean full = dot >= 0 ? text.length() - dot > 2 : text.length() >= 7;
        for (int d = text.isEmpty() ? 1 : 0; d <= 9 && !full; d++) ring.add(String.valueOf(d));
        if (text.isEmpty()) return;
        if (dot < 0) ring.add(".");
        ring.add(DELETE);
        ring.add(NEXT);
        if (full) at = ring.size() - 1;
    }

    /** False when it would be too long: then nothing changes. */
    boolean dial(String digits) {
        String t = Keypad.number(text, digits).replaceFirst("^0+(?=[0-9])", "");
        if (!t.matches("[0-9]{0,7}([.][0-9]{0,2})?")) return false;
        before = undo = null;
        text = t;
        offer();
        return true;
    }

    void turn(int steps) { before = undo = null; at = Math.floorMod(at + steps, ring.size()); }

    /** True when next was picked. */
    boolean click() {
        String c = ring.get(at);
        if (c.equals(NEXT)) return true;
        before = text;
        undo = null;
        text = c.equals(DELETE) ? text.substring(0, text.length() - 1) : text + c;
        offer();
        return false;
    }

    /** A double click: takes back its first click and the digit before that. False if there was nothing. */
    boolean back() {
        undo = text;
        if (before != null && before.length() < text.length()) text = before;
        before = null;
        boolean any = !undo.isEmpty();
        if (!text.isEmpty()) text = text.substring(0, text.length() - 1);
        offer();
        return any;
    }

    /** The double click was the start of a hold. */
    void restore() { if (undo != null) { text = undo; undo = null; offer(); } }

    String line() { return dialled ? text + "_" : text + "[" + ring.get(at) + "]"; }
}
