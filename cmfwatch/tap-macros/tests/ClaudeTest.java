package dev.local.macros;

import java.util.*;

/** What a Claude page is read as: the state of a session, and where its latest output begins. */
public class ClaudeTest {
    static void is(Object a, Object b) { if (!Objects.equals(a, b)) throw new AssertionError(a + " is not " + b); }
    static List<String[]> talk(String... lines) { // "P words", "U yours", "T something done"
        List<String[]> l = new ArrayList<>();
        for (String s : lines) l.add(new String[]{s.substring(0, 1), s.substring(2)});
        return l;
    }
    static String flat(List<String[]> l) { StringBuilder b = new StringBuilder(); for (String[] s : l) b.append(s[0]).append(s[1]).append('|'); return b.toString(); }

    public static void main(String[] a) {
        is(Claude.state("Fix the clock", "Fix the clock, Pinned, Working, 2 minutes ago"), "Working, 2 min ago");
        is(Claude.state("Fix, now", "Fix, now, Idle, 11 hours ago"), "Idle, 11 h ago");
        is(Claude.state("Disconnected", ""), null); is(Claude.state("", "x"), null);

        is(Claude.latest(talk("U do it", "P first", "T Ran a command", "P Done.", "P It works."), false), "Done. It works.");
        is(Claude.latest(talk("P old", "U do it", "P now", "T Running", "U queued"), false), "now"); // still running, one waiting
        is(Claude.latest(talk("P Done.", "P It works."), false), null); // begins further up
        is(Claude.latest(talk("P Done.", "P It works."), true), "Done. It works.");
        is(Claude.latest(talk("U do it"), false), null); is(Claude.latest(talk("U do it"), true), "");

        List<String[]> low = talk("P b", "P c", "P d");
        is(flat(Claude.join(talk("U q", "P a", "P b", "P c"), low)), "Uq|Pa|Pb|Pc|Pd|");
        is(flat(Claude.join(talk("P x", "P y"), low)), "Px|Py|Pb|Pc|Pd|"); // nothing in common
        is(flat(Claude.join(low, low)), "Pb|Pc|Pd|"); is(flat(Claude.join(low, new ArrayList<>())), "Pb|Pc|Pd|");
        is(flat(Claude.join(talk("P b", "P z", "P a", "P b"), low)), "Pb|Pz|Pa|Pb|Pc|Pd|"); // the same line twice
        String rows = "Row: 0 root_id=primary, title=Nothing\nRow: 1 root_id=home, title=Documents";
        is(Claude.storage(rows), "Nothing"); is(Claude.storage(rows + "\nRow: 2 root_id=1A2B-3C4D, title=SanDisk, 32"), "SanDisk, 32"); is(Claude.storage("No result found."), "");
        System.out.println("Claude tests passed");
    }
}
