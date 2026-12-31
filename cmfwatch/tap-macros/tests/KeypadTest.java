package dev.local.macros;

import java.io.FileInputStream;
import java.util.List;

public class KeypadTest {
    static void is(Object a, Object b) { if (!a.equals(b)) throw new AssertionError(a + " is not " + b); }
    static String keys(String w) { StringBuilder b = new StringBuilder(); for (char c : w.toCharArray()) b.append(Keypad.key(c)); return b.toString(); }
    public static void main(String[] a) throws Exception {
        Words w = new Words(new FileInputStream("res/raw/words.txt"), "");
        is(keys("adgjmptw"), "23456789"); is(keys("sz"), "79");
        is(Keypad.presses("4433555555666"), "hello");
        is(w.keypad("4663").get(0), "good"); is(w.keypad("4663").contains("home"), true);
        is(w.keypad("4433555555666").get(0), "hello"); is(w.keypad("43556").get(0), "hello");
        w.learn("machane"); is(w.keypad(keys("machane")).get(0), "machane");
        is(new Words(new FileInputStream("res/raw/words.txt"), "").keypad(keys("ihjas")).size() > 1, true);
        for (String d : new String[]{"2", "9999999999", "7777", "234567892345678923456789"}) is(w.keypad(d).isEmpty(), false);

        Speller.keypad = w::keypad;
        Speller s = new Speller(w::order, "", "leave");
        is(s.line(), "Dial to type"); is(s.typed, false);
        is(s.click(), Speller.Did.NOTHING); is(s.text(), ""); is(s.turn(1), false);
        is(s.dial("43556"), Speller.Did.TYPED); is(s.text(), "Hello"); is(s.typed, true);
        s.dial("4663"); is(s.text(), "Hello good");
        is(s.help("x", "y").startsWith("Turn: "), true);
        is(s.turn(1), true); String other = s.text(); is(other.startsWith("Hello ") && !other.endsWith("good"), true);
        s.turn(-1); is(s.text(), "Hello good"); s.turn(-1); is(s.text(), "Hello 4663"); s.turn(1); is(s.text(), "Hello good");
        s.click(); is(s.turn(1), false); is(s.text(), "Hello good"); // on the way to the dial pad
        s.dial("1"); is(s.text(), "Hello good."); s.dial("4"); is(s.text(), "Hello good. I");
        s.dial("**"); is(s.text(), "Hello good."); s.dial("0"); s.dial("9370"); is(s.text().startsWith("Hello good. "), true); is(s.text().endsWith(" "), true);
        is(s.dial("#"), Speller.Did.SEND);
        s.clear(); is(s.text(), ""); is(s.dial("693#"), Speller.Did.SEND); is(s.text().length(), 3);
        s.clear(); s.dial("43556"); s.dial("*"); is(s.text(), "Hell"); s.dial("666"); is(s.text().startsWith("Hell") && !s.text().contains(" "), true);
        s.clear(); s.dial("0100"); is(s.text(), "100"); s.dial("111"); is(s.text(), "100?"); s.turn(1); is(s.text(), "100!");
        s.clear(); s.dial("4663043556"); is(s.text(), "Good hello"); s.dial("46630"); is(s.text(), "Good hello good ");
        s.dial("04663"); is(s.text().trim().endsWith("good"), true);
        s.clear(); s.dial("***"); is(s.text(), ""); is(s.back(), false);
        s.dial("43556"); is(s.back(), true); is(s.text(), "Hell"); s.restore(); is(s.text(), "Hello");
        s = new Speller(w::order, "See you", "leave"); s.dial("8"); is(s.text().startsWith("See you "), true);
        is(Speller.idle() < 1000, true);
        s.until = 0; is(s.turn(1), false);

        int first = 0, n = 0; StringBuilder miss = new StringBuilder(); // how often the first guess is right
        Words fresh = new Words(new FileInputStream("res/raw/words.txt"), "");
        for (String x : ("ok bro yes i am coming where are you now will call later thanks da no not today what time is the class tomorrow "
                + "wait for me at home in ten minutes sorry was busy did eat good night see on way can send it to").split(" ")) {
            List<String> all = fresh.keypad(keys(x)); n++;
            if (all.get(0).equals(x)) first++; else miss.append(x).append(all.contains(x) ? "(" + all.indexOf(x) + ") " : "(missing) ");
        }
        System.out.println("First guess right for " + first + " of " + n + ". Not: " + miss);
        long t = System.nanoTime(); for (int i = 0; i < 50; i++) fresh.keypad("4663"); System.out.println("One word takes " + (System.nanoTime() - t) / 50000 + " us");
        Speller.keypad = null;
        System.out.println("Keypad tests passed");
    }
}
