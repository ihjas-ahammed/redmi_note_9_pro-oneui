package dev.local.macros;

/** What is sent for a dial position and word, read back the way the watchface does. */
public class DialTest {
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    private static String shown(int step, int word) {
        byte[] p = new byte[199];
        WatchLink.fill(p, step, word);
        int now = (p[1] & 255) - 100, air = (p[5] & 255) << 8 | p[6] & 255;
        check(now >= 52 && now < 130 && air < 756 && (p[0] & 255) >= 54, "ranges");
        int[] l = {(p[0] & 255) % 27, (p[7] & 255) % 27, ((p[2] & 255) - 100) % 27, ((p[3] & 255) - 100) % 27, air % 27, air % 28};
        StringBuilder b = new StringBuilder().append((char) ('A' + now % 26)).append((now - 52) / 26).append(' ');
        for (int x : l) if (x > 0) b.append((char) ('@' + x));
        return b.toString();
    }
    private static int word(String s) { int w = 0; for (char c : s.toCharArray()) w = LetterMode.add(w, c - 'A'); return w; }

    public static void main(String[] a) {
        check(shown(0, 0).equals("A0 A"), shown(0, 0));
        check(shown(1, 0).equals("A1 A") && shown(2, 0).equals("A2 B") && shown(3, 0).equals("B0 B"), "steps");
        check(shown(-1, 0).equals("Z2 A") && shown(78, 0).equals("A0 A"), shown(-1, 0));
        check(shown(33, word("HEL")).equals("L0 HELL"), shown(33, word("HEL")));
        check(shown(0, word("ZYXWVU")).equals("A0 ZYXWVU"), "six letters stay");
        check(word("ABCDEFG") == word("ABCDEF"), "no seventh");
        for (int i = 0; i < 26; i++) for (int j = 0; j < 26; j++) { String w = "ABCD" + (char) ('A' + i) + (char) ('A' + j); check(shown(0, word(w)).equals("A0 " + w), w); }
        check(LetterMode.drop(word("ZZZZZZ")) == word("ZZZZZ") && LetterMode.drop(word("A")) == 0 && LetterMode.drop(0) == 0, "take back");
        System.out.println("Dial tests passed");
    }
}
