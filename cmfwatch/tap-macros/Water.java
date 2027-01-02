package dev.local.macros;

import java.util.*;

/** Water reminders without any Android: when they come, and the card on which the crown sets the glasses. */
final class Water {
    static final int[] HOURS = {8, 10, 12, 14, 16, 18, 20, 22};
    static final int MOST = 12;
    static final long AGAIN = 10 * 60000L;
    static final int REPEATS = 5;
    static final long REPEAT = 5 * 60000L;

    /** The next reminder after this moment, on the clock of that time zone. */
    static long next(long now, TimeZone zone) {
        Calendar c = Calendar.getInstance(zone);
        for (int day = 0; ; day++) for (int h : HOURS) {
            c.setTimeInMillis(now);
            c.add(Calendar.DAY_OF_MONTH, day);
            c.set(Calendar.HOUR_OF_DAY, h);
            c.set(Calendar.MINUTE, 0);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
            if (c.getTimeInMillis() > now) return c.getTimeInMillis();
        }
    }

    /** The watch was busy or away: soon again, unless the next one comes first. */
    static long later(long now, TimeZone zone) { return Math.min(now + AGAIN, next(now, zone)); }

    /** Nobody answered the card that came at shown: the next time, or 0 after the reminder and its REPEATS. asked: cards so far. */
    static long repeat(long shown, long now, TimeZone zone, int asked) {
        return asked > REPEATS ? 0 : Math.min(Math.max(shown + REPEAT, now + 60000L), next(now, zone));
    }

    private int glasses = 1, today = -1; // today: in Miles already, -1 when not known
    private boolean saving;

    void turn(int steps) { if (!saving) glasses = Math.max(0, Math.min(MOST, glasses + steps)); }
    void today(int n) { today = n; }
    int glasses() { return glasses; }
    boolean saving() { return saving; }

    /** Held: what to add to Miles, or 0 when nothing is to be sent, now or at all. */
    int save() {
        if (saving || glasses == 0) return 0;
        saving = true;
        return glasses;
    }
    /** Miles said no, so nothing was written: the same number can be held again. */
    void failed() { saving = false; }

    static String count(int n) { return n + (n == 1 ? " glass" : " glasses"); }
    static String saved(int total, String checked) {
        return (total < 0 ? "In Miles" : "Today: " + total) + (checked == null || checked.isEmpty() ? "" : ". " + (checked.length() > 30 ? checked.substring(0, 29) + "…" : checked) + " checked");
    }
    String title() { return "Water: " + count(glasses); }
    String text() { return "Turn to change, hold to save" + (today < 0 ? "" : ". Today: " + today); }
}
