package dev.local.macros;

import java.io.FileInputStream;
import java.util.List;

public class KeypadTest {
    static void is(Object a, Object b) { if (!a.equals(b)) throw new AssertionError(a + " is not " + b); }
    static String keys(String w) { return Keypad.press(w); }
    public static void main(String[] a) throws Exception {
        Words w = new Words(new FileInputStream("res/raw/words.txt"), "");
        is(keys("abc"), "222222"); is(keys("hello"), "4433555555666"); is(keys("sz"), "77779999");
        String on = "2abc3def4ghi5jkl6mno7pqrs8tuv9wxyz"; char key = 0; int press = 0; // every key alone, as printed on the face
        for (char c : on.toCharArray()) { if (c < 'a') { key = c; press = 0; continue; } is(w.keypad(String.valueOf(key).repeat(++press)).get(0), "" + c); }
        is(w.keypad("4433555555666").get(0), "hello"); is(w.keypad("66666").subList(0, 2), List.of("no", "on"));
        is(w.keypad("46666663").get(0), "good"); is(Keypad.presses("good", "4666663"), false);
        w.learn("machane"); is(w.keypad(keys("machane")).get(0), "machane");
        for (String x : "ihjas njan enthaa poda".split(" ")) is(w.keypad(keys(x)).contains(x), true); // in no list
        for (String d : new String[]{"2", "9999999999", "77777", "234567892345678923456789", "2222222222222222222222222222222222222222"}) is(w.keypad(d).isEmpty(), false);
        for (String d : new String[]{"9999999999", "77777", "2345678923456789"}) for (String x : w.keypad(d)) is(keys(x), d);

        Speller.keypad = w::keypad;
        Speller s = new Speller(w::order, "", "leave");
        String hello = keys("hello"), good = keys("good");
        is(s.title("To Ann"), "To Ann"); is(s.help("To Ann", "hold sends"), "_"); is(s.typed, false);
        is(s.click(), Speller.Did.NOTHING); is(s.text(), ""); is(s.turn(1), false);
        is(s.dial(hello), Speller.Did.TYPED); is(s.text(), "Hello"); is(s.typed, true); is(s.help("x", "y"), "Hello_");
        s.dial("0" + good); is(s.text(), "Hello good"); is(s.help("x", "y"), "Hello good_");
        s.dial("066666"); is(s.text(), "Hello good no"); is(s.turn(1), true); is(s.text(), "Hello good on");
        s.turn(-1); s.turn(-1); is(s.text(), "Hello good 66666"); s.turn(1); is(s.text(), "Hello good no");
        s.click(); is(s.turn(1), false); is(s.text(), "Hello good no"); // on the way to the dial pad
        s.dial("***"); is(s.text(), "Hello good"); is(s.sent, false);
        s.dial("1"); is(s.text(), "Hello good."); s.dial("0444"); is(s.text(), "Hello good. I");
        s.dial("**"); is(s.text(), "Hello good."); s.dial("0"); s.dial(keys("yes") + "0"); is(s.text(), "Hello good. Yes ");
        is(s.dial("#"), Speller.Did.SEND);
        s.clear(); is(s.text(), ""); is(s.sent, true); s.dial("#"); is(s.sent, true); is(s.dial("66655#"), Speller.Did.SEND); is(s.text(), "Ok"); is(s.sent, false);
        s.clear(); s.dial(hello); s.dial("*"); is(s.text(), "Hell"); s.dial("666"); is(s.text(), "Hello"); s.dial("22"); is(s.text(), "Hellob"); s.dial("0"); s.dial("22"); is(s.text(), "Hellob b");
        s.clear(); s.dial("0100"); is(s.text(), "100"); s.dial("0108"); is(s.text(), "100 108"); s.dial("****"); s.dial("111"); is(s.text(), "100?"); s.turn(1); is(s.text(), "100!");
        s.clear(); s.dial(good + "0" + hello); is(s.text(), "Good hello"); s.dial("0" + good + "0"); is(s.text(), "Good hello good ");
        s.clear(); s.dial(hello); s.dial("0" + keys("he") + "0444"); is(s.text(), "Hello he I"); // not a number
        s.dial("0500"); s.turn(-1); is(s.text(), "Hello he I 500");
        s.clear(); is(s.dial("##123"), Speller.Did.TYPED); is(s.text(), "123"); is(s.dial("##"), Speller.Did.TYPED); is(s.text(), "123"); is(s.dial("#"), Speller.Did.SEND);
        s.clear(); is(s.dial("##100#"), Speller.Did.SEND); is(s.text(), "100"); is(s.dial("0##9876543210"), Speller.Did.TYPED); is(s.text(), "100 9876543210");
        s.clear(); s.dial(hello + "0##2030##0" + good); is(s.text(), "Hello 2030 good"); s.dial("##12*5"); is(s.text(), "Hello 2030 good15"); // letters again, and deleting in a number
        s.clear(); is(s.dial("###"), Speller.Did.SEND); is(s.dial("66655##"), Speller.Did.TYPED); is(s.text(), "Ok");
        Speller box = new Speller((start, first) -> "abc", "", "leave", true); // a box for numbers
        is(box.help("Code", ""), Keypad.CARE);
        is(box.dial("250"), Speller.Did.TYPED); is(box.text(), "250"); box.dial("*5"); is(box.text(), "255"); is(box.turn(1), false);
        is(box.dial("#"), Speller.Did.SEND); is(box.text(), "255"); box.clear(); is(box.dial("##100#"), Speller.Did.SEND); is(box.text(), "100");
        box.clear(); is(box.dial("12#50"), Speller.Did.TYPED); is(box.text(), "12.50"); box.clear(); box.dial("0044"); is(box.text(), "0044"); box.dial("****1"); is(box.text(), "1");
        s.clear(); s.dial("***"); is(s.text(), ""); is(s.back(), false);
        s.dial(hello); is(s.back(), true); is(s.text(), "Hell"); s.restore(); is(s.text(), "Hello");
        s = new Speller(w::order, "See you", "leave"); s.dial("8"); is(s.text(), "See yout");
        s.until = 0; is(s.turn(1), false);
        s = new Speller(w::order, "x".repeat(80), "leave"); is(s.help("x", "y"), "…" + "x".repeat(50) + "_");

        int first = 0, n = 0; StringBuilder miss = new StringBuilder(); // how often the first guess is right
        Words fresh = new Words(new FileInputStream("res/raw/words.txt"), "");
        for (String x : ("ok bro yes i am coming where are you now will call later thanks da no not today what time is the class tomorrow "
                + "wait for me at home in ten minutes sorry was busy did eat good night see on way can send it to").split(" ")) {
            List<String> all = fresh.keypad(keys(x)); n++;
            if (all.get(0).equals(x)) first++; else miss.append(x).append(all.contains(x) ? "(" + all.indexOf(x) + ") " : "(missing) ");
        }
        System.out.println("First guess right for " + first + " of " + n + ". Not: " + miss);
        long t = System.nanoTime(); for (int i = 0; i < 50; i++) fresh.keypad("4433555555666"); System.out.println("One word takes " + (System.nanoTime() - t) / 50000 + " us");
        Speller.keypad = null;
        System.out.println("Keypad tests passed");
    }
}
