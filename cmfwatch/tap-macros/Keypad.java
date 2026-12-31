package dev.local.macros;

import java.util.*;
import java.util.function.Function;

/**
 * Reads a number dialled on the watch as text, as an old phone's keypad types: 2 is a, 22 is b, 222 is c. A dialled number
 * has no pauses, so 66666 can be no or on, and the word list decides. 1 is a symbol (press again for the next), 0 a space,
 * * deletes, # sends.
 */
final class Keypad {
    static final String SYMBOLS = ".,?!'-:/@";
    private static final String[] KEYS = {"abc", "def", "ghi", "jkl", "mno", "pqrs", "tuv", "wxyz"};
    private static final int MOST = 12;

    static char key(char letter) {
        for (int k = 0; k < KEYS.length; k++) if (KEYS[k].indexOf(letter) >= 0) return (char) ('2' + k);
        return 0;
    }
    static String letters(char key) { return KEYS[key - '2']; }

    /** The keys to press for a word: hello is 4433555555666. */
    static String press(String word) {
        StringBuilder b = new StringBuilder();
        for (char l : word.toCharArray()) { char k = key(l); if (k != 0) b.append(String.valueOf(k).repeat(letters(k).indexOf(l) + 1)); }
        return b.toString();
    }
    static boolean presses(String word, String digits) {
        int at = 0;
        for (int i = 0; i < word.length(); i++) {
            char k = key(word.charAt(i));
            if (k == 0) return false;
            for (int n = letters(k).indexOf(word.charAt(i)); n >= 0; n--) if (at == digits.length() || digits.charAt(at++) != k) return false;
        }
        return at == digits.length();
    }

    /** As the phone itself reads it without pauses: every letter takes as many presses as it can. */
    static String presses(String digits) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < digits.length(); ) {
            String on = letters(digits.charAt(i));
            int n = 1;
            while (n < on.length() && i + n < digits.length() && digits.charAt(i + n) == digits.charAt(i)) n++;
            b.append(on.charAt(n - 1));
            i += n;
        }
        return b.toString();
    }

    /**
     * Every text this dial can mean after what is there already, best first. The last one is the number itself.
     * glue: the last thing done was deleting, so a word goes on without a space.
     */
    static List<String> read(String before, String dial, boolean glue, Function<String, List<String>> words) {
        String d = dial.replace("#", "");
        List<String> all = new ArrayList<>(List.of(before));
        for (int i = 0; i < d.length(); ) {
            char c = d.charAt(i);
            int end = i;
            if (c >= '2' && c <= '9') while (end < d.length() && d.charAt(end) >= '2' && d.charAt(end) <= '9') end++;
            else while (end < d.length() && d.charAt(end) == c) end++;
            int n = end - i;
            String text = all.get(0);
            all = new ArrayList<>();
            if (c == '0') all.add(text + " ".repeat(n));
            else if (c == '*') { all.add(text.substring(0, Math.max(0, text.length() - n))); glue = true; }
            else if (c == '1') for (int k = 0; k < SYMBOLS.length(); k++) all.add(text + SYMBOLS.charAt((n - 1 + k) % SYMBOLS.length()));
            else {
                String start = gap(text, glue);
                for (String w : words.apply(d.substring(i, end))) if (all.size() < MOST) all.add(start + shape(start, w));
            }
            if (c != '*') glue = false;
            i = end;
        }
        if (d.matches("[0-9]+") && !d.matches("0+")) { // 0 before a number keeps it from being an emergency number: 0100
            boolean marked = d.matches("0[1-9]*[01].*");
            String number = gap(before, glue) + (d.length() > 1 && d.charAt(0) == '0' ? d.substring(1) : d);
            all.remove(number);
            all.add(marked ? 0 : all.size(), number);
        }
        return all;
    }

    private static String gap(String text, boolean glue) {
        return glue || text.isEmpty() || Character.isWhitespace(text.charAt(text.length() - 1)) ? text : text + " ";
    }

    /** Capital at the start of a sentence, as a phone keyboard does, and for I. */
    static String shape(String before, String word) {
        String t = before.trim();
        boolean gap = before.isEmpty() || Character.isWhitespace(before.charAt(before.length() - 1));
        boolean start = t.isEmpty() || gap && ".?!".indexOf(t.charAt(t.length() - 1)) >= 0;
        return start || gap && word.equals("i") ? word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1) : word;
    }
}
