package dev.local.macros;

import java.util.*;
import java.util.function.Function;

/**
 * Reads a number dialled on the watch as text, as an old phone's keypad types: 2 is a, 22 is b, 222 is c. A dialled number
 * has no pauses, so 66666 can be no or on, and the word list decides. 1 is a symbol (press again for the next), 0 a space,
 * * deletes, # sends, ## starts a number and does not send: ##123 is 123, and another ## goes back to letters.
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
     * Only a 0 makes a space (the user's rule), so one word can be dialled in parts.
     */
    static List<String> read(String before, String dial, Function<String, List<String>> words) {
        String d = dial;
        boolean number = false;
        List<String> all = new ArrayList<>(List.of(before));
        for (int i = 0; i < d.length(); ) {
            char c = d.charAt(i);
            int end = i;
            if (c == '#') {
                boolean two = d.startsWith("##", i);
                if (two) number = !number;
                i += two ? 2 : 1;
                continue;
            }
            if (number && c != '*') while (end < d.length() && Character.isDigit(d.charAt(end))) end++;
            else if (c >= '2' && c <= '9') while (end < d.length() && d.charAt(end) >= '2' && d.charAt(end) <= '9') end++;
            else while (end < d.length() && d.charAt(end) == c) end++;
            int n = end - i;
            String text = all.get(0);
            all = new ArrayList<>();
            if (number && c != '*') all.add(text + d.substring(i, end));
            else if (c == '0') all.add(text + " ".repeat(n));
            else if (c == '*') all.add(text.substring(0, Math.max(0, text.length() - n)));
            else if (c == '1') for (int k = 0; k < SYMBOLS.length(); k++) all.add(text + SYMBOLS.charAt((n - 1 + k) % SYMBOLS.length()));
            else {
                for (String w : words.apply(d.substring(i, end))) if (all.size() < MOST) all.add(text + shape(text, w));
            }
            i = end;
        }
        if (!d.contains("##")) d = d.replace("#", "");
        if (d.matches("[0-9]+") && !d.matches("0+")) { // 0 before a number keeps it from being an emergency number: 0100
            boolean marked = d.startsWith("01"), zero = d.length() > 1 && d.charAt(0) == '0';
            String plain = zero ? gap(before) + d.substring(1) : before + d;
            all.remove(plain);
            all.add(marked ? 0 : all.size(), plain);
        }
        return all;
    }

    /** Shown in an empty number box: 100, 101, 102, 108 and 112 alone are real emergency calls and never reach it. */
    static final String CARE = "For 100 dial ##100";

    /** The same for a box that takes only numbers: digits as they are, * deletes, # between them is the point, and ## changes nothing. */
    static String number(String before, String dial) {
        StringBuilder b = new StringBuilder(before);
        String d = sends(dial) ? dial.substring(0, dial.length() - 1) : dial;
        for (int i = 0; i < d.length(); i++) {
            char c = d.charAt(i);
            if (c == '*') { if (b.length() > 0) b.setLength(b.length() - 1); }
            else if (c != '#') b.append(c);
            else if (d.startsWith("##", i)) i++;
            else if (b.indexOf(".") < 0) b.append(b.length() == 0 ? "0." : ".");
        }
        return b.toString();
    }

    /** Whether a dial ends in the # that sends. Two of them are the start or end of a number. */
    static boolean sends(String dial) { return (dial.length() - dial.replaceAll("#+$", "").length()) % 2 == 1; }

    /** That 0 is also the space, unless there is one or nothing stands before it. */
    private static String gap(String text) {
        return text.isEmpty() || Character.isWhitespace(text.charAt(text.length() - 1)) ? text : text + " ";
    }

    /** Capital at the start of a sentence, as a phone keyboard does, and for I. */
    static String shape(String before, String word) {
        String t = before.trim();
        boolean gap = before.isEmpty() || Character.isWhitespace(before.charAt(before.length() - 1));
        boolean start = t.isEmpty() || gap && ".?!".indexOf(t.charAt(t.length() - 1)) >= 0;
        return start || gap && word.equals("i") ? word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1) : word;
    }
}
