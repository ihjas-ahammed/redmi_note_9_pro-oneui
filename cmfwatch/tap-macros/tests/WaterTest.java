package dev.local.macros;

import java.time.*;
import java.util.*;

public class WaterTest {
    private static void is(Object got, Object want) { if (!Objects.equals(got, want)) throw new AssertionError(got + ", not " + want); }
    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    private static long at(String t) { return LocalDateTime.parse(t).atZone(ZONE).toInstant().toEpochMilli(); }
    private static String next(String t) { return text(Water.next(at(t), TimeZone.getTimeZone(ZONE))); }
    private static String later(String t) { return text(Water.later(at(t), TimeZone.getTimeZone(ZONE))); }
    private static String text(long t) { return Instant.ofEpochMilli(t).atZone(ZONE).toLocalDateTime().toString(); }

    public static void main(String[] a) {
        List<String> day = new ArrayList<>();
        for (long t = at("2027-01-01T22:00"); day.size() < 9; ) { t = Water.next(t, TimeZone.getTimeZone(ZONE)); day.add(text(t).substring(8)); }
        is(day, List.of("02T08:00", "02T10:00", "02T12:00", "02T14:00", "02T16:00", "02T18:00", "02T20:00", "02T22:00", "03T08:00"));
        is(next("2027-01-02T07:59:59.999"), "2027-01-02T08:00");
        is(next("2027-01-02T08:00:00.001"), "2027-01-02T10:00");
        is(next("2027-01-31T23:10"), "2027-02-01T08:00");
        is(later("2027-01-02T08:00"), "2027-01-02T08:10");
        is(later("2027-01-02T09:55"), "2027-01-02T10:00");
        TimeZone zone = TimeZone.getTimeZone(ZONE);
        long shown = at("2027-01-02T08:00");
        // Nobody answers: every 5 minutes from card to card, 5 times.
        List<String> asked = new ArrayList<>();
        for (int n = 1; ; n++) {
            long again = Water.repeat(shown, shown + 2 * 60000, zone, n);
            if (again == 0) break;
            asked.add(text(again).substring(11));
            shown = again;
        }
        is(asked, List.of("08:05", "08:10", "08:15", "08:20", "08:25"));
        is(text(Water.repeat(at("2027-01-02T08:00"), at("2027-01-02T08:07"), zone, 1)), "2027-01-02T08:08"); // keys were used for long
        is(text(Water.repeat(at("2027-01-02T09:57"), at("2027-01-02T09:59"), zone, 2)), "2027-01-02T10:00");
        // A clock that goes forward an hour in the night: still 8 o'clock.
        TimeZone berlin = TimeZone.getTimeZone("Europe/Berlin");
        long eve = ZonedDateTime.of(2027, 3, 27, 23, 0, 0, 0, berlin.toZoneId()).toInstant().toEpochMilli();
        is(Instant.ofEpochMilli(Water.next(eve, berlin)).atZone(berlin.toZoneId()).toLocalDateTime().toString(), "2027-03-28T08:00");

        Water w = new Water();
        is(w.title() + "|" + w.text(), "Water: 1 glass|Turn to change, hold to save");
        w.today(3);
        w.turn(1);
        is(w.title() + "|" + w.text(), "Water: 2 glasses|Turn to change, hold to save. Today: 3");
        w.turn(-5);
        is(w.title(), "Water: 0 glasses");
        is(w.save(), 0);
        is(w.saving(), false);
        w.turn(99);
        is(w.glasses(), Water.MOST);
        w.turn(-10);
        is(w.save(), 2);
        is(w.save(), 0); // held twice: added once
        w.turn(1);
        is(w.glasses(), 2);
        w.failed();
        is(w.save(), 2);
        is(Water.saved(5, null), "Today: 5");
        is(Water.saved(5, "NOON"), "Today: 5. NOON checked");
        is(Water.saved(-1, ""), "In Miles");
        System.out.println("Water tests passed");
    }
}
