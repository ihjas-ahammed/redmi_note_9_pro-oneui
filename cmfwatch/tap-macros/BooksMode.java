package dev.local.macros;

import android.content.Context;
import android.content.Intent;
import android.os.*;
import android.util.Log;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Dial 44: pick a book from Play Books and read it on the watch, three lines at a time. A turn brings the next card and
 * the real page is turned along, so Play Books keeps your place. BookPage does the reading as root.
 */
final class BooksMode implements WatchMode {
    private static final int TOP = 10;
    private static final long IDLE = 15 * 60000L;

    private static final class Book { String id, title; int read; }

    private final Context c;
    private final WatchCard card;
    private final Screen screen;
    private final Crown crown;
    private final HelperLink helper;
    private final Runnable end;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final PowerManager.WakeLock awake;
    private volatile boolean closed;
    private boolean busy = true;

    private List<Book> all = new ArrayList<>(), list = new ArrayList<>();
    private boolean results; // list holds what a search found
    private int at;          // list.size() is Search in the main list
    private volatile Speller speller;
    private Book open;       // the one being read
    private Pages text;      // non-null once it is on the screen
    private final Map<Integer, String> about = new HashMap<>(); // the place of each page, such as p12/340
    private int reader;      // the page Play Books is on
    private Integer goal;    // the page it should turn to
    private boolean start, finish; // nothing before or after what is loaded
    private int pending;     // a turn not shown yet: 1 on, -1 back
    private final Pages.Pace paced = new Pages.Pace();
    private long shownAt;
    private final Runnable next = this::advance;
    private final Runnable single = () -> { if (!closed && text != null) step(true); };

    BooksMode(Context c, String channel, Crown crown, Runnable end) {
        this.c = c;
        this.crown = crown;
        this.end = end;
        awake = c.getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tapmacros:books");
        awake.setReferenceCounted(false);
        Lines.load(c);
        card = new WatchCard(c, channel, "Books ON", "Turn to pick · click reads · hold or dial 44 to exit");
        screen = new Screen(c);
        helper = new HelperLink(c, BookPage.class, BookPage.SOCKET, "");
        touched();
        new Thread(() -> Typing.prepare(c), "words").start();
        ask("list");
        if (screen.usable()) { // with the phone in use, show Play Books there too
            Intent i = c.getPackageManager().getLaunchIntentForPackage(BookPage.APP);
            if (i != null) io.execute(() -> {
                try { if (!closed) AdbShell.run(Root.launchCommand(BookPage.APP, i.getComponent().getClassName(), false) + " >/dev/null 2>&1"); }
                catch (Exception e) { Log.w("BooksMode", e); }
            });
        }
    }

    private void touched() {
        main.removeCallbacks(end);
        main.postDelayed(end, IDLE);
        awake.acquire(IDLE + 5000);
    }

    // ---- the list

    private void show(boolean now) {
        if (at >= list.size() && !results) card.show("Search", "Click to type a title · hold exits", now);
        else if (list.isEmpty()) card.show("Nothing found", "Hold to go back", now);
        else {
            Book b = list.get(at);
            String place = (at + 1) + "/" + list.size() + (b.read > 0 ? " · " + b.read + "% read" : "");
            if (Lines.width(b.title) <= Lines.TITLE) card.show(b.title, place, now); else card.show(place, b.title, now);
        }
    }

    private void home(boolean now) {
        speller = null;
        open = null;
        results = false;
        list = new ArrayList<>(all.subList(0, Math.min(TOP, all.size())));
        at = 0;
        show(now);
    }

    private void write(boolean now) { card.show(speller.title("Search books"), speller.help("Search books", "hold searches"), now); }

    /** Letters that lead to a title you own come first. */
    private Speller.Guess titles() {
        List<String> words = new ArrayList<>();
        for (Book b : all) words.addAll(Arrays.asList(b.title.toLowerCase(Locale.ROOT).split("[^a-z]+")));
        Typing.words(c).gboard(String.join(" ", words)); // so that they can be dialled
        return (start, first) -> {
            int[] n = new int[27];
            for (String w : words) if (!w.isEmpty() && w.startsWith(start)) n[w.length() == start.length() ? 26 : w.charAt(start.length()) - 'a']++;
            String rest = Typing.words(c).order(start, first);
            List<Character> out = new ArrayList<>();
            for (char x : rest.toCharArray()) out.add(x);
            if (n[26] > 0 && !start.isEmpty() && !out.contains(' ')) out.add(' ');
            out.sort(Comparator.comparingInt(x -> -n[x == ' ' ? 26 : x - 'a'])); // equal ones keep their order
            StringBuilder b = new StringBuilder();
            for (char x : out) b.append(x);
            return b.toString();
        };
    }

    private void search() {
        String typed = speller.text().trim();
        if (typed.isEmpty()) { home(true); return; }
        speller = null;
        results = true;
        list = new ArrayList<>();
        for (Book b : all) if (Pages.matches(b.title, typed)) list.add(b);
        String start = typed.toLowerCase(Locale.ROOT);
        list.sort(Comparator.comparing(b -> !b.title.toLowerCase(Locale.ROOT).startsWith(start)));
        at = 0;
        show(true);
    }

    private void read(Book b) {
        open = b;
        text = null;
        card.show("Opening", b.title, true);
        ask("open " + b.id);
    }

    // ---- the page

    private static final long GAP = 450; // Bluetooth and the popup need this long for a card

    private void step(boolean on) {
        if (text == null || !paced.turn(on, SystemClock.elapsedRealtime())) return;
        pending = on ? 1 : -1;
        advance();
    }

    private void advance() {
        main.removeCallbacks(next);
        if (closed || text == null || pending == 0) return;
        long wait = shownAt + GAP - SystemClock.elapsedRealtime();
        if (wait > 0) { main.postDelayed(next, wait); return; }
        boolean on = pending > 0;
        // A whole card first, so nothing is shown twice or half: goes on when the page is here.
        if (!text.ready(on) && !(on ? finish : start)) { turnTo(on ? text.last + 1 : text.first - 1); return; }
        pending = 0;
        if (text.move(on) == 0) {
            shownAt = SystemClock.elapsedRealtime();
            card.show(on ? "End of the book" : "Start of the book", text.text(), true);
            return;
        }
        page();
        // Fetch the next page before it is needed, and keep Play Books on a page you can see.
        if (on && !text.ready(true) && !finish) turnTo(text.last + 1);
        else if (!text.shows(reader)) turnTo(text.here());
    }

    private void page() {
        shownAt = SystemClock.elapsedRealtime();
        String place = about.getOrDefault(text.here(), "");
        card.show(place.isEmpty() ? open.title : place, text.text(), true);
        c.getSharedPreferences("bookCards", 0).edit().putString(open.id, text.mark()).apply();
    }

    private void turnTo(int number) {
        goal = number;
        if (!busy && goal != reader) ask((goal > reader ? "next " : "prev ") + open.id);
    }

    private void turned(boolean forward, boolean changed, String place, String words) {
        if (!changed) {
            goal = null;
            if (forward && reader == text.last) finish = true;
            if (!forward && reader == text.first) start = true;
            advance();
            return;
        }
        reader += forward ? 1 : -1;
        about.put(reader, brief(place));
        if (reader > text.last) text.append(words);
        else if (reader < text.first) text.prepend(words);
        if (goal != null && goal != reader) turnTo(goal); else goal = null;
        advance();
    }

    /** "Chapter, page 12 of 340" as "p12/340"; anything else as it is, if short. */
    static String brief(String about) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?i)\\bpages? (\\S+?)(?: (?:to|and|-) \\S+)? of (\\d+)").matcher(about);
        if (m.find()) return "p" + m.group(1) + "/" + m.group(2);
        return about.length() <= 30 ? about : "";
    }

    private void ask(String command) {
        busy = true;
        io.execute(() -> {
            if (closed) return;
            String reply;
            try {
                reply = !command.equals("list") && !screen.prepare() ? "L" : helper.ask(command);
            } catch (Exception e) {
                Log.w("BooksMode", e);
                helper.close();
                reply = "E\t" + BookPage.pack("Try again");
            }
            String got = reply;
            main.post(() -> { if (!closed) { busy = false; handle(command, got.split("\t", -1)); } });
        });
    }

    private void handle(String command, String[] r) {
        if (r[0].equals("B")) {
            all = new ArrayList<>();
            for (int i = 1; i + 2 < r.length; i += 3) {
                Book b = new Book();
                b.id = BookPage.text(r[i]);
                b.title = BookPage.text(r[i + 1]);
                b.read = Integer.parseInt(BookPage.text(r[i + 2]));
                all.add(b);
            }
            home(false);
            return;
        }
        boolean here = open != null && command.endsWith(" " + open.id);
        if (!here && !command.equals("list")) return; // left the book meanwhile
        if (!r[0].equals("P")) {
            card.show(r[0].equals("L") ? "Lock screen stayed on" : "Not opened", r[0].equals("L") ? (LockWidget.skipping(c) ? "Click to try again" : "Set your lock widget to OFF, then click") : BookPage.text(r[1]), true);
            goal = null;
            pending = 0;
            if (text == null) open = null; // a click opens it again
            return;
        }
        String words = BookPage.text(r[3]);
        if (!command.startsWith("open")) { turned(command.startsWith("next"), r[1].equals("1"), BookPage.text(r[2]), words); return; }
        reader = 0;
        goal = null;
        start = finish = false;
        pending = 0;
        about.clear();
        about.put(0, brief(BookPage.text(r[2])));
        text = new Pages(words, Pages.marked(words, c.getSharedPreferences("bookCards", 0).getString(open.id, "")));
        page();
    }

    // ---- the crown

    @Override public void turn(int steps) {
        touched();
        if (speller != null) { if (speller.turn(steps)) write(false); return; }
        if (open != null) {
            main.removeCallbacks(single); // pressed a little while turning: that is one step
            step(steps > 0);
            return;
        }
        int n = list.size() + (results ? 0 : 1);
        if (all.isEmpty() || n == 0) return;
        at = Math.floorMod(at + steps, n);
        show(false);
    }

    @Override public boolean typing() { return speller != null; }
    @Override public void dial(String digits) {
        touched();
        if (speller.dial(digits) == Speller.Did.SEND) search(); else write(true);
    }

    @Override public void click(int count) {
        touched();
        if (speller != null) {
            if (count == 2) { if (speller.back()) write(true); else home(true); return; }
            if (count == 3) { home(true); return; }
            if (count > 3) return;
            switch (speller.click()) {
                case SEND: search(); break;
                case LEAVE: home(true); break;
                case NOTHING: break;
                default: write(true);
            }
            return;
        }
        if (open != null) { // one click reads on, a double click goes back
            main.removeCallbacks(single);
            if (count == 1 && text != null) main.postDelayed(single, crown.settles(SystemClock.elapsedRealtime()));
            else if (count == 2 && text != null) toList();
            return;
        }
        if (count == 2 && results) { home(true); return; }
        if (count > 1 || busy) return;
        if (all.isEmpty()) { ask("list"); return; }
        if (at < list.size()) read(list.get(at));
        else if (!results) { speller = new Speller(titles(), "", "back to list"); write(true); }
    }

    @Override public void notDouble() { if (speller != null) speller.restore(); }

    private void toList() {
        main.removeCallbacks(single);
        main.removeCallbacks(next);
        if (text != null && !busy && reader != text.here()) turnTo(text.here()); // leave Play Books where you stopped
        open = null;
        text = null;
        show(true);
    }

    /** From the page or a search back to the list. On the list it exits. */
    @Override public boolean hold() {
        touched();
        if (speller != null) { search(); return false; }
        if (open != null) { toList(); return false; }
        if (results) { home(true); return false; }
        return true;
    }

    @Override public void taken() { screen.taken(); }

    @Override public void close(boolean again) {
        main.removeCallbacksAndMessages(null);
        card.close("Books OFF", WatchCard.bye(again));
        closed = true;
        screen.release();
        boolean goHome = screen.usable();
        io.execute(() -> { screen.leave(goHome); helper.close(); });
        io.shutdown();
        if (awake.isHeld()) awake.release();
    }
}
