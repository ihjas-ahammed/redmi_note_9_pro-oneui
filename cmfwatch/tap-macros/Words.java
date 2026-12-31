package dev.local.macros;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Offline guess for the next letter: 14,000 common English words, the words Gboard has learned from you, and the
 * words you have sent from the watch, which count most. Word list: wordfreq (CC BY-SA 4.0), see README.
 */
final class Words {
    private static final long LEARNED = 60000; // one sent word weighs like a fairly common English word
    // Replies are chat, and the list above comes mostly from books and the web.
    private static final String CHAT = "hello hey hi ok okay yes yeah no bro bruh thanks thank sorry wait coming later haha yk lol sure";
    // How short replies tend to begin, with a rough weight each.
    private static final String OPENERS = "ok:40 okay:20 yes:35 yeah:25 no:30 i:35 hi:20 hey:18 hello:12 thanks:15 thank:10 sure:12 sorry:12 "
            + "wait:12 what:15 where:8 when:8 why:7 who:4 how:8 good:12 great:6 nice:8 bro:10 da:5 lol:6 haha:8 not:8 now:5 just:6 im:12 its:7 "
            + "on:6 at:4 in:5 u:4 you:8 we:6 let:5 can:6 will:6 did:4 do:5 done:7 coming:8 call:5 later:5 maybe:5 but:4 and:3 so:4 see:4 tell:4 the:5 this:4 that:5 there:3 my:3 go:3 got:4 then:4 all:3 enough:1 right:4 ready:4 same:3 perfect:2 please:4 of:2 oh:6 xd:1 never:2 fine:4";
    private final TreeMap<String, Integer> openers = new TreeMap<>(); // how your own sent texts began
    // In chat these win over the word on the same keys that is commoner in books: no before on, me before of.
    private static final String[] TALK = "no me am da night".split(" ");
    private static final long CHAT_WEIGHT = 200000;
    private static final long GBOARD_WEIGHT = 8000;
    private final TreeMap<String, Long> chat = new TreeMap<>(); // chat words and Gboard's
    private final String[] word;
    private final long[] weight;
    private final long[][] after = new long[27][27]; // letter pairs, for words nobody has listed; 26 = word edge
    final TreeMap<String, Integer> mine = new TreeMap<>();

    Words(InputStream in, String saved) throws IOException {
        ArrayList<String> w = new ArrayList<>();
        ArrayList<Long> n = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) {
                int gap = line.indexOf(' ');
                if (gap > 0) { w.add(line.substring(0, gap)); n.add(Long.parseLong(line.substring(gap + 1))); }
            }
        }
        word = w.toArray(new String[0]);
        weight = new long[word.length];
        for (int i = 0; i < word.length; i++) { weight[i] = n.get(i); pairs(word[i], weight[i]); }
        for (String s : CHAT.split(" ")) { chat.put(s, CHAT_WEIGHT); pairs(s, CHAT_WEIGHT); }
        for (String s : saved.split(" ")) {
            int colon = s.indexOf(':');
            if (colon > 1 && s.charAt(0) == '^') openers.put(s.substring(1, colon), Integer.parseInt(s.substring(colon + 1)));
            else if (colon > 0) add(s.substring(0, colon), Integer.parseInt(s.substring(colon + 1)));
        }
    }

    private void pairs(String w, long n) {
        int last = 26;
        for (int i = 0; i < w.length(); i++) { int c = w.charAt(i) - 'a'; after[last][c] += n; last = c; }
        after[last][26] += n;
    }

    private void add(String w, int times) {
        mine.merge(w, times, Integer::sum);
        pairs(w, LEARNED * times);
    }

    /** Words from Gboard's own history, so names and Manglish are known from the start. */
    void gboard(String list) {
        for (String w : list.split("\\s+")) if (w.matches("[a-z]{1,16}") && Arrays.binarySearch(word, w) < 0 && chat.putIfAbsent(w, GBOARD_WEIGHT) == null) pairs(w, GBOARD_WEIGHT);
    }

    /** Remembers the words of a sent text. */
    void learn(String text) {
        String begin = text.toLowerCase(Locale.ROOT).trim().split("[^a-z]+", 2)[0];
        if (!begin.isEmpty() && begin.length() <= 16 && (openers.containsKey(begin) || openers.size() < 300)) openers.merge(begin, 1, Integer::sum);
        for (String w : text.toLowerCase(Locale.ROOT).split("[^a-z]+")) if (!w.isEmpty() && w.length() <= 16) add(w, 1);
        while (mine.size() > 2000) { // forget the rarest
            String least = null;
            for (Map.Entry<String, Integer> e : mine.entrySet()) if (least == null || e.getValue() < mine.get(least)) least = e.getKey();
            mine.remove(least);
        }
    }

    /** Words for a row of keys 2-9, one press per letter, likeliest first. Then spellings, for a word nobody has listed. */
    List<String> keypad(String digits) {
        Map<String, Long> fit = new HashMap<>();
        for (int i = 0; i < word.length; i++) if (fits(word[i], digits)) fit.put(word[i], weight[i]);
        chat.forEach((w, n) -> { if (fits(w, digits)) fit.merge(w, n, Long::sum); });
        mine.forEach((w, n) -> { if (fits(w, digits)) fit.merge(w, LEARNED * n, Long::sum); });
        for (String w : TALK) fit.computeIfPresent(w, (k, n) -> n * 6);
        List<String> out = new ArrayList<>(fit.keySet());
        out.sort((x, y) -> fit.get(x).equals(fit.get(y)) ? x.compareTo(y) : Long.compare(fit.get(y), fit.get(x)));
        while (out.size() > 8) out.remove(out.size() - 1);
        String old = Keypad.presses(digits), guess = guess(digits);
        boolean pressed = old.length() * 3 <= digits.length() * 2; // many repeats: typed the old way, 44 33 555 555 666
        for (String s : pressed ? new String[]{old, guess} : new String[]{guess, old}) if (!out.contains(s)) out.add(s);
        return out;
    }

    private static boolean fits(String w, String digits) {
        if (w.length() != digits.length()) return false;
        for (int i = 0; i < w.length(); i++) if (Keypad.key(w.charAt(i)) != digits.charAt(i)) return false;
        return true;
    }

    /** The spelling whose letters most often follow each other. */
    private String guess(String digits) {
        Map<Character, String> best = new HashMap<>();
        Map<Character, Double> cost = new HashMap<>();
        best.put('{', "");
        cost.put('{', 0.0); // '{' follows z: the word's edge, 26
        for (int i = 0; i <= digits.length(); i++) {
            Map<Character, String> b = new HashMap<>();
            Map<Character, Double> k = new HashMap<>();
            for (char to : (i < digits.length() ? Keypad.letters(digits.charAt(i)) : "{").toCharArray())
                for (char from : best.keySet()) {
                    long all = 27;
                    for (long n : after[from - 'a']) all += n;
                    double c = cost.get(from) - Math.log((after[from - 'a'][to - 'a'] + 1.0) / all);
                    if (!k.containsKey(to) || c < k.get(to)) { k.put(to, c); b.put(to, best.get(from) + (to == '{' ? "" : to)); }
                }
            best = b;
            cost = k;
        }
        return best.get('{');
    }

    String saved() {
        StringBuilder b = new StringBuilder();
        mine.forEach((w, n) -> b.append(w).append(':').append(n).append(' '));
        openers.forEach((w, n) -> b.append('^').append(w).append(':').append(n).append(' '));
        return b.toString().trim();
    }

    /** Every letter that can come next after this start of a word, likeliest first, with a space where a finished word would rank. */
    String order(String start, boolean first) { return order(start, null); }

    char next(String start) { return order(start, null).charAt(0); }

    /** For answers: the first word is guessed from how replies usually begin, how yours do, and what was asked. */
    Speller.Guess reply(String asked) {
        Map<String, Long> open = new TreeMap<>();
        for (String s : OPENERS.split(" ")) { int colon = s.indexOf(':'); open.put(s.substring(0, colon), 100000L * Integer.parseInt(s.substring(colon + 1))); }
        String a = asked.toLowerCase(Locale.ROOT).trim();
        if (a.endsWith("?")) for (String w : new String[]{"yes", "no", "yeah"}) open.merge(w, 6000000L, Long::sum);
        for (String w : a.split("[^a-z]+")) {
            if (w.matches("hi|hey|hello|good|happy|bye")) open.merge(w, 8000000L, Long::sum); // greetings are returned
            if (w.matches("thanks|thank|thx")) open.merge("welcome", 8000000L, Long::sum);
        }
        openers.forEach((w, n) -> open.merge(w, 2000000L * n, Long::sum));
        return (start, first) -> order(start, first ? open : null);
    }

    private String order(String start, Map<String, Long> openers) {
        long[] score = new long[27];
        if (start.matches("[a-z]*")) {
            int i = Arrays.binarySearch(word, start);
            if (i < 0) i = -i - 1;
            for (; i < word.length && word[i].startsWith(start); i++) score[slot(word[i], start)] += weight[i];
            add(score, chat, start);
            for (Map.Entry<String, Integer> e : mine.tailMap(start, true).entrySet()) {
                if (!e.getKey().startsWith(start)) break;
                score[slot(e.getKey(), start)] += LEARNED * e.getValue();
            }
            if (openers != null) {
                for (int k = 0; k < 27; k++) score[k] /= 20; // how words start in general says little about replies
                for (Map.Entry<String, Long> e : openers.entrySet()) if (e.getKey().startsWith(start)) score[slot(e.getKey(), start)] += e.getValue();
            }
        }
        // Letters no listed word has here follow by how often they stand after the last letter.
        int last = start.isEmpty() ? 26 : start.charAt(start.length() - 1) - 'a';
        long[] pair = last < 0 || last > 26 ? new long[27] : after[last].clone();
        boolean known = false;
        for (int k = 0; k < 26; k++) known |= score[k] > 0;
        if (start.isEmpty()) score[26] = 0;
        boolean space = score[26] > 0 || (!known && start.length() >= 3);
        List<Integer> all = new ArrayList<>();
        for (int k = 0; k < 27; k++) if (k < 26 || space) all.add(k);
        all.sort((x, y) -> score[x] != score[y] ? Long.compare(score[y], score[x]) : Long.compare(pair[y], pair[x]));
        StringBuilder b = new StringBuilder();
        for (int k : all) b.append(k == 26 ? ' ' : (char) ('a' + k));
        return b.toString();
    }

    private static void add(long[] score, TreeMap<String, Long> from, String start) {
        for (Map.Entry<String, Long> e : from.tailMap(start, true).entrySet()) {
            if (!e.getKey().startsWith(start)) break;
            score[slot(e.getKey(), start)] += e.getValue();
        }
    }

    private static int slot(String w, String start) { return w.length() == start.length() ? 26 : w.charAt(start.length()) - 'a'; }
}
