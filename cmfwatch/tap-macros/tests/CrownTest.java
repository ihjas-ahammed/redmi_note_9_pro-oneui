package dev.local.macros;

public class CrownTest {
    static Crown c = new Crown();
    static void key(int code, long at, int want) {
        int got = c.key(code, at);
        if (got != want) throw new AssertionError(Integer.toHexString(code) + " at " + at + " gave " + got + ", not " + want);
    }
    static void yes(boolean b) { if (!b) throw new AssertionError(); }
    public static void main(String[] a) {
        int P = Crown.PRESS, R = Crown.CLICK, H = Crown.HELD;
        // Recorded on the watch, 27 Dec, 13:13: a click, a double tap, two holds, a click after a hold.
        key(P, 10792, 0); key(R, 10934, 1);
        key(P, 12137, 0); key(R, 12242, 1); key(P, 12306, 2); key(R, 12842, 0);
        key(P, 17849, 0); key(Crown.LONG, 18408, H); yes(!c.wasEarly()); key(Crown.HOLD, 19881, 0); key(Crown.LONG_RELEASE, 20431, 0);
        key(P, 21152, 0); key(R, 21364, 1);
        key(P, 22939, 0); key(R, 23102, 1);
        key(P, 26189, 0); key(Crown.LONG, 26538, H); key(Crown.LONG_RELEASE, 27768, 0);
        // Recorded 14:15: three triple taps, two without their last release, then a hold.
        long t = 100000;
        key(P, t + 21754, 0); key(R, t + 21832, 1); key(P, t + 21967, 2); key(R, t + 22538, 0); key(P, t + 22654, 3);
        key(P, t + 24024, 0); key(R, t + 24143, 1); key(P, t + 24262, 2); key(R, t + 24849, 0); key(P, t + 24950, 3);
        key(P, t + 26019, 0); key(R, t + 26170, 1); key(P, t + 26305, 2); key(R, t + 26904, 0); key(P, t + 26978, 3); key(R, t + 27026, 0);
        key(P, t + 28872, 0); key(Crown.LONG, t + 29244, H); key(Crown.LONG_RELEASE, t + 30129, 0);
        // Two separate choices, and a turn between two clicks.
        key(P, 200000, 0); key(R, 200080, 1); key(P, 200450, 0); key(R, 200500, 1);
        key(P, 210000, 0); key(R, 210050, 1); key(Crown.FORWARD, 210100, 0); key(P, 210200, 0); key(R, 210250, 1);
        // A click, then at once a hold.
        key(P, 220000, 0); key(R, 220100, 1); key(P, 220300, 2); key(Crown.LONG, 220700, H); yes(c.wasEarly()); yes(!c.wasEarly());
        // Lost press signals.
        key(R, 230000, 1); key(R, 230200, 2);
        key(Crown.HOLD, 240000, H); key(Crown.HOLD_6S, 243500, 0); key(Crown.LONG, 249000, H);
        key(Crown.LONG, 252000, H);
        key(P, 260000, 0); c = new Crown();
        key(P, 250000, 0); key(R, 250100, 1); yes(c.settles(250100) == 310); yes(c.settles(251000) == 0);
        System.out.println("Crown click tests passed");
    }
}
