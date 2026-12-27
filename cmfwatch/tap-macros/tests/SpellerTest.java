package dev.local.macros;

import java.io.FileInputStream;

public class SpellerTest {
    static void is(Object a, Object b) { if (!a.equals(b)) throw new AssertionError(a + " is not " + b); }
    static int cost;
    static void type(Speller s, String c) {
        int i = s.ring().indexOf(c), n = s.ring().size();
        cost += Math.min(i, n - i) + 1;
        s.turn(i);
        is(s.click(), Speller.Did.TYPED);
    }
    public static void main(String[] a) throws Exception {
        Words w = new Words(new FileInputStream("res/raw/words.txt"), "");
        Speller s = new Speller(w::order, "", "back to list");
        String ring = String.join("", s.ring());
        is(ring.substring(26), "0123456789.,?!'back to listsenddeletespace"); // letters, numbers, symbols
        s.turn(s.ring().indexOf("h")); is(s.line(), "[H]"); s.click();
        is(s.ring().get(0), "e");                 // HE first
        is(s.ring().indexOf("a") < s.ring().indexOf("b"), true); // then by how likely, not A to Z
        is(s.ring().indexOf("o") < s.ring().indexOf("c"), true);
        s.click(); is(s.text(), "He");
        s.turn(-1); is(s.line(), "He[space]");
        s.turn(-1); is(s.line(), "He[delete]");
        s.click(); is(s.text(), "H");
        s.turn(-3); is(s.click(), Speller.Did.SEND);
        s.turn(-1); is(s.click(), Speller.Did.LEAVE);
        is(s.text(), "H");
        s.clear(); is(s.text(), ""); is(s.typed, false);
        String say = "Hello bro. I am on the way";
        for (char c : say.toLowerCase().toCharArray()) type(s, c == ' ' ? Speller.SPACE : String.valueOf(c));
        is(s.text(), say);
        is(w.next("th"), 'e'); is(w.next("the"), ' '); is(w.next("wha"), 't');
        System.out.println(say.length() + " characters took " + cost + " crown moves");
        for (int i = 0; i < 3; i++) w.learn("Evideya machane");
        is(w.next("evi"), 'd'); is(w.next("evid"), 'e'); is(w.next("evidey"), 'a'); is(w.next("mach"), 'a');
        is(new Words(new FileInputStream("res/raw/words.txt"), w.saved()).next("evidey"), 'a');
        is(Character.isDefined(w.next("zxqv")), true);
        s = new Speller(w::order, "", "x"); type(s, "h"); type(s, "e"); type(s, "y"); s.click(); s.back(); is(s.text(), "He"); // the extra letter and y
        s.back(); is(s.text(), "H"); type(s, "a"); s.turn(-2); s.click(); s.back(); is(s.text(), ""); // delete, twice
        is(s.back(), false); is(s.text(), ""); s.click(); is(s.back(), false); is(s.text(), "");
        type(s, "o"); type(s, "k"); is(s.back(), true); is(s.text(), ""); s.restore(); is(s.text(), "Ok"); s.restore(); is(s.text(), "Ok"); is(s.typed, true);
        w.gboard("machaane evide 12a x@y"); is(w.next("machaa"), 'n');
        s = new Speller(w::order, "", "x"); type(s, "a"); String t = s.text();
        is(s.hint(t, new String[]{"zebra", "Aqua"}), true); is(s.line(), "A[Q]"); 
        s.turn(1); is(s.hint(t, new String[]{"aloe"}), false); s.turn(-1);
        is(s.hint("other", new String[]{"aloe"}), false);
        is(s.hint(t, new String[]{"a"}), true); is(s.line(), "A[space]"); s.turn(-1); is(s.line(), "A[space]"); s.turn(-1); is(s.line(), "A[delete]");
        s = new Speller(w::order, "Existing text ", "close keyboard");
        is(s.typed, false); is(s.line().startsWith("Existing text ["), true);
        is(ScreenCursor.isSend("Send", null), true); is(ScreenCursor.isSend("", "com.whatsapp:id/send"), true);
        is(ScreenCursor.isSend("Send money", null), false); is(ScreenCursor.isSend("", "x:id/send_location"), false);
        Speller.Guess g = w.reply("");
        System.out.println("replies start " + g.order("", true) + " | asked " + w.reply("Coming today?").order("", true) + " | after th " + g.order("th", false) + " | after o " + g.order("o", true));
        is(w.reply("Are you there?").order("", true).startsWith("y"), true); is(w.reply("hey bro").order("", true).charAt(0), 'h');
        is(g.order("ok", true).charAt(0), ' '); is(g.order("", true).length(), 26); is(g.order("the", false).charAt(0), ' ');
        for (int i = 0; i < 30; i++) w.learn("machane evideya");
        is(w.reply("").order("", true).charAt(0), 'm');
        is(new Words(new FileInputStream("res/raw/words.txt"), w.saved()).reply("").order("", true).charAt(0), 'm');
        int moves = 0; String[] says = {"Ok bro", "Yes I am coming", "Where are you now", "I will call you later", "Thanks da", "No not today"};
        Words fresh = new Words(new FileInputStream("res/raw/words.txt"), "");
        int letters = 0;
        for (String x : says) { cost = 0; Speller y = new Speller(fresh.reply(""), "", "x"); for (char k : x.toLowerCase().toCharArray()) type(y, k == ' ' ? Speller.SPACE : "" + k); moves += cost; letters += x.length(); }
        System.out.println(letters + " letters of replies took " + moves + " crown moves");
        System.out.println("Crown keyboard tests passed");
    }
}
