package dev.local.macros;

import java.io.FileInputStream;
import java.util.*;

public class PagesTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }
    static String bare(String s) { return Lines.plain(s).replace(" ", ""); }

    public static void main(String[] a) throws Exception {
        Lines.load(new FileInputStream("res/raw/watchfont.bin"));
        check(Lines.width("the") == 11 + 20 + 19 && Lines.width("\u4e00") == 32, "widths " + Lines.width("the"));
        String odd = "It was \u201Cplain\u201D prose \u2014 and more. ".repeat(12) + "\u0d12\u0d30\u0d41 \u0d35\u0d3e\u0d15\u0d4d\u0d15\u0d4d ".repeat(20) + "x".repeat(200);
        for (String l : Lines.wrap(odd)) check(Lines.width(l) <= Lines.WIDTH && l.getBytes("UTF-8").length <= 41 && !l.isEmpty(), "line " + l);
        check(bare(String.join(" ", Lines.wrap(odd))).equals(bare(odd)), "no letter lost");
        check(Lines.wrap(" \n ").isEmpty() && Lines.fit("Short one").equals("Short one"), "short");
        String cut = Lines.fit("many words ".repeat(20));
        check(Lines.wrap(cut).size() == 3 && cut.endsWith("...") && Lines.fitTitle("W".repeat(40)).endsWith("..."), "a cut shows");
        // A made-up book of 5 pages, read from the middle page to the end, back to the start, then on again at random.
        Random dice = new Random(4);
        String[] book = new String[5];
        int n = 0;
        for (int i = 0; i < book.length; i++) {
            StringBuilder b = new StringBuilder();
            for (int k = 0; k < 60; k++) b.append("w").append(n++).append(dice.nextInt(9) == 0 ? ". " : " ");
            book[i] = b.toString().trim();
        }
        Pages p = new Pages(book[2], 0);
        List<String> cards = new ArrayList<>();
        cards.add(p.text());
        while (true) {
            while (!p.ready(true) && p.last < 2) p.append(book[2 + p.last + 1]);
            if (p.move(true) == 0) break;
            check(Lines.wrap(p.text()).size() <= 3, "fits");
            cards.add(p.text());
        }
        check(bare(String.join(" ", cards)).equals(bare(book[2] + " " + book[3] + " " + book[4])), "every word once, in order");
        check(cards.size() >= 20, "cards " + cards.size());
        for (int i = cards.size() - 2; i >= 0; i--) { check(p.move(false) < 0 && p.text().equals(cards.get(i)), "back to card " + i); }
        int guard = 0;
        while (true) { while (!p.ready(false) && p.first > -2) p.prepend(book[2 + p.first - 1]); if (p.move(false) == 0) break; check(guard++ < 500, "back"); }
        check(p.text().startsWith("w0"), "start");
        p = new Pages(book[1], 0);
        for (int i = 0; i < 3; i++) p.move(true);
        check(new Pages(book[1], Pages.marked(book[1], p.mark())).text().equals(p.text()), "place kept");
        check(Pages.marked(book[2], p.mark()) == 0, "another page");
        long[] at = {0, 478, 1543, 2833, 5347, 5606, 9280, 9509}; // his own turns at 17:03: pairs are one flick
        Pages.Pace pace = new Pages.Pace();
        StringBuilder took = new StringBuilder();
        for (long t : at) took.append(pace.turn(true, 1000000 + t) ? 1 : 0);
        check(took.toString().equals("10111010"), "flicks " + took);
        check(new Pages("", 0).text().startsWith("[no words"), "picture page");

        check(Pages.matches("Concepts of Modern Physics", "phys conc") && Pages.matches("Quantum-Mechanics", "me") && !Pages.matches("Optics", "tics"), "search");
        check(BooksMode.brief("Page 12 of 340").equals("p12/340") && BooksMode.brief("Chapter1, page 83 of 190").equals("p83/190"), "place");
        check(BooksMode.brief("Cover").equals("Cover") && BooksMode.brief("z".repeat(50)).isEmpty(), "place text");
        System.out.println("Pages tests passed");
    }
}
