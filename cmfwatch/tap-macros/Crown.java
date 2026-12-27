package dev.local.macros;

/**
 * Turns the crown's raw key codes into clicks, quick double and triple clicks, and one hold per press.
 * Seen from this watch: press, then either a click release, or long press (0.5 s), hold (2 s), 6 s and long release.
 * In a quick series the second release comes about 0.6 s late and the third is often lost, so a second or third
 * click counts as soon as it is pressed.
 */
final class Crown {
    static final int PRESS = 0x20000001, CLICK = 0x04000001, LONG = 0x10000001, HOLD = 0x00200001,
            HOLD_6S = 0x00400001, LONG_RELEASE = 0x02000001, FORWARD = 30, BACK = 31;
    /** Presses closer together than this belong together. Two separate choices are never this fast. */
    static final long QUICK = 350;
    private static final long NEVER = -100000;
    static final int NONE = 0, HELD = -1;

    private long down = NEVER;      // the press not released yet
    private long last = NEVER;      // the press of the latest click
    private long stalled = NEVER;   // when a release arrived too late to be true
    private long heldAt = NEVER;
    private boolean held, early;    // early: the current press was already counted
    private int count;

    /** Returns NONE, HELD, or the number of this click in a quick series: 1, 2, 3 and so on. */
    int key(int code, long now) {
        switch (code) {
            case PRESS:
                down = now;
                held = false;
                early = count > 0 && (now - last <= QUICK || now - stalled <= 200);
                if (!early) return NONE;
                last = now;
                return ++count;
            case CLICK: {
                boolean known = now - down < 1500;
                // Half a second down would have been a long press, so this release was held up on its way.
                stalled = known && now - down > 450 ? now : NEVER;
                long at = known ? down : now;
                down = NEVER;
                if (known && early) { early = false; return NONE; }
                count = !known && now - last <= QUICK ? count + 1 : 1;
                last = at;
                return count;
            }
            case LONG: case HOLD: case HOLD_6S:
                // Later stages of the same press do nothing more, even if its press signal was lost.
                if (held && now - heldAt < 7000 && !(code == LONG && now - heldAt > 1000)) return NONE;
                held = true;
                heldAt = now;
                end();
                return HELD;
            case FORWARD: case BACK:
                end();
                return NONE;
            default: return NONE;
        }
    }

    private void end() { count = 0; last = stalled = NEVER; }

    /** The hold now reported began as what looked like another quick click. Ask right after HELD. */
    boolean wasEarly() { boolean e = early; early = false; return e; }

    /** How long until the last click can no longer become a double click. */
    long settles(long now) { return Math.max(0, last + QUICK + 60 - now); }
}
