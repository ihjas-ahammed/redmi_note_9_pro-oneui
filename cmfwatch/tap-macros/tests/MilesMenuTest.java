package dev.local.macros;

import java.util.*;
import org.json.*;

/** Dial 11 against a made-up Miles, with answers in the shape of the real one. */
public class MilesMenuTest implements MilesMenu.Host {
    static void is(Object a, Object b) { if (!a.equals(b)) throw new AssertionError(a + " is not " + b); }
    static void has(String text, String part) { if (!text.contains(part)) throw new AssertionError("\"" + text + "\" lacks " + part); }

    String title = "", text = "", asked = "";
    long now = 1000000;
    MilesMenu menu;
    final Map<String, List<String>> picks = new HashMap<>();
    public void card(String t, String s, boolean n) { title = t; text = s; }
    public void ask(String... c) { asked = String.join(" ", c); }
    public Speller.Guess words() { return (start, first) -> "abcdefghijklmnopqrstuvwxyz"; }
    public void typed(String t) {}
    public List<String> recent(String l) { return picks.getOrDefault(l, List.of()); }
    public void picked(String l, String n) { picks.put(l, List.of(n)); }
    public long now() { return now += 10000; }

    void reply(String command, String data) throws JSONException { reply(command, data, null); }
    void reply(String command, String data, String undo) throws JSONException {
        is(asked, command);
        is(menu.waiting(), true);
        menu.answered(new JSONObject("{\"ok\":true,\"data\":" + data + (undo == null ? "" : ",\"undo\":\"" + undo + "\"") + "}"));
    }
    void to(String t) {
        for (int i = 0; i < 30 && !title.startsWith(t); i++) menu.turn(1);
        has(title, t);
    }
    void open(String t) { to(t); menu.click(); }
    void digits(String n) {
        for (char d : n.toCharArray()) { for (int i = 0; i < 12 && !title.endsWith("[" + d + "]"); i++) menu.turn(1); menu.click(); }
    }

    static String task(boolean a, boolean b, boolean done) {
        return "{\"id\":\"t1\",\"name\":\"Thesis\",\"daily\":false,\"done\":" + done + ",\"steps_done\":" + (a ? 1.0 : 0.0) + ",\"steps_total\":2,\"steps\":["
                + "{\"id\":\"n\",\"name\":\"A note\",\"info\":true},{\"id\":\"p\",\"name\":\"Part\",\"done\":" + (a && b) + ",\"steps\":["
                + "{\"id\":\"s1\",\"name\":\"Read\",\"done\":" + a + "},{\"id\":\"s2\",\"name\":\"Write\",\"done\":" + b + "}]}]}";
    }
    static final String RUNS = "[{\"task_id\":\"t1\",\"task\":\"Thesis\",\"line\":\"Study\",\"running\":true,\"minutes\":75}]";
    static final String TASKS = "[{\"id\":\"t0\",\"name\":\"Old\",\"line\":\"Study\",\"done\":true},{\"id\":\"t1\",\"name\":\"Thesis\",\"line\":\"Study\",\"done\":false,\"steps_done\":0.5,\"steps_total\":2}]";
    static String goals(boolean done, int count) {
        return "{\"date\":\"x\",\"daily\":[{\"id\":\"g1\",\"title\":\"Call\",\"kind\":\"check\",\"done\":" + done + "},{\"id\":\"g2\",\"title\":\"Water\",\"kind\":\"count\",\"done\":" + (count >= 8) + ",\"value\":" + count + ".0,\"target\":8.0}],"
                + "\"weekly\":[{\"id\":\"g3\",\"title\":\"Study 5h\",\"kind\":\"time\",\"done\":false,\"minutes\":90.0,\"target_minutes\":300.0}],\"monthly\":[]}";
    }
    static final String MONEY = "{\"total\":21492.5,\"accounts\":[{\"id\":\"a1\",\"name\":\"Bank\",\"type\":\"bank\",\"balance\":10155.0},{\"id\":\"a2\",\"name\":\"Cash\",\"type\":\"cash\",\"balance\":11337.5}],"
            + "\"limits\":{\"day\":{\"limit\":1241.0,\"spent\":279.0},\"week\":{\"limit\":100.0,\"spent\":150.0},\"month\":{\"limit\":null,\"spent\":8056.0}},\"this_month\":{\"income\":13800.0,\"expense\":8056.0}}";

    void run() throws JSONException {
        menu = new MilesMenu(this);
        is(title, "Routine");
        reply("timer status", "[]");
        is(title, "Routine");
        is(menu.twice(), false);
        is(menu.hold(), true); // nothing to go back to

        // A project from the list: start, check step by step, add one, finish, undo.
        open("Projects");
        is(menu.blank(), true);
        reply("tasks list --projects", TASKS);
        is(title, "Thesis"); has(text, "0.50/2"); // the open one first
        menu.click();
        reply("tasks show t1", task(false, false, false));
        is(title, "Start");
        menu.click(); menu.click(); // the second is ignored while Miles writes
        is(menu.hold(), false); // and it cannot be left either
        reply("timer start t1", RUNS, "u1");
        is(title, "Read"); has(text, "Step 0/2"); // the running task's step comes first
        menu.click();
        reply("tasks check t1 s1", task(true, false, false), "u2");
        is(title, "Write");
        menu.turn(-1);
        is(title, "Undo"); has(text, "Checked Read");
        menu.click();
        reply("undo u2", "{\"undone\":\"u2\"}");
        reply("tasks show t1", task(false, false, false));
        is(title, "Read");
        open("Add next step");
        is(menu.typing(), true);
        menu.click(); menu.turn(1); menu.click(); is(title, "Ab[A]");
        menu.hold();
        reply("steps next t1 Ab", task(true, false, false), "u3");
        is(menu.typing(), false); is(title, "Write");
        menu.click();
        reply("tasks check t1 s2", task(true, true, false), "u4");
        is(title, "Finish");
        menu.click();
        reply("tasks check t1", task(true, true, true), "u5");
        reply("timer stop t1", "{\"task\":\"Thesis\",\"logged\":[{\"id\":\"s\"}]}", "u6");
        is(title, "Stopped"); has(text, "time logged");
        menu.turn(1); // only "Done" and Undo are left
        is(title, "Undo"); has(text, "Stopped Thesis");
        menu.click();
        reply("undo u6", "{}");
        reply("timer status", RUNS); // it may run again, so look
        reply("tasks show t1", task(true, true, true));
        is(title, "Stop"); has(text, "1h 15m");
        is(menu.twice(), true);
        reply("tasks list --projects", TASKS);
        is(title, "Thesis"); has(text, "running");
        is(menu.hold(), false);
        reply("timer status", RUNS);
        is(title, "Projects"); // stays there; the running task is before the list
        to("Thesis"); has(text, "Running");

        // Goals: the picked one stays picked, a time goal leads to its task.
        open("Goals");
        reply("goals list", goals(false, 7));
        is(title, "Call");
        menu.click();
        reply("goals check g1", "{}", "u7");
        reply("goals list", goals(true, 7));
        is(title, "Call"); has(text, "done · click unchecks");
        open("Water");
        reply("goals progress g2 +1", "{}", "u8");
        reply("goals list", goals(true, 8));
        is(title, "Water"); has(text, "8/8");
        to("Study 5h"); has(text, "1h 30m of 5h");
        menu.click();
        reply("goals show g3", "{\"id\":\"g3\",\"tasks\":[{\"link\":\"l1|t1\",\"name\":\"Thesis\"}]}");
        reply("tasks show t1", task(false, false, false));
        is(title, "Read");
        menu.hold(); reply("goals list", goals(true, 8)); is(title, "Study 5h");
        menu.hold(); // home; its answer never comes
        open("Finance");
        reply("finance show", MONEY);
        is(title, "Balance 21,492.50"); has(text, "Bank 10,155");
        to("Today"); is(title, "Today: 962 left"); to("Week"); is(title, "Week: 50 over"); to("Month"); has(text, "no limit");

        // An expense, with a wrong digit taken back.
        open("Spend");
        digits("129"); is(title, "129[0]");
        menu.turn(1); menu.twice(); is(title, "12[0]");
        menu.click(); is(title, "120[0]");
        menu.hold();
        String cats = "[{\"id\":\"c1\",\"name\":\"Food\",\"type\":\"expense\"},{\"id\":\"c2\",\"name\":\"Bus\",\"type\":\"expense\"},{\"id\":\"c3\",\"name\":\"Pay\",\"type\":\"income\"}]";
        reply("finance categories", cats);
        open("Bus"); open("Cash");
        is(title, "Spend 120?"); is(text, "Bus · Cash · click logs it · hold: back");
        menu.click();
        reply("finance spend 120 --category c2 --account a2", "{\"id\":\"x\",\"balance\":11217.5}", "u9");
        is(title, "Logged 120"); has(text, "Cash now 11,217.50");
        reply("finance show", MONEY);
        is(title, "Logged 120"); // stays readable
        menu.turn(1);
        open("Spend"); digits("5"); menu.hold();
        reply("finance categories", cats);
        is(title, "Bus"); // the last one first
        menu.click(); is(title, "Cash"); menu.click();
        menu.click();
        menu.failed("Miles did not answer", true);
        is(title, "Not sure it worked");
        menu.hold(); menu.hold(); reply("finance categories", cats);
        menu.hold(); is(menu.waiting(), true);
        menu.failed("offline", false); is(title, "Not done");
        menu.hold();
        open("Goals"); menu.failed("offline", false); has(text, "click tries again");
        menu.click(); reply("goals list", "{\"daily\":[]}"); is(title, "No goals");
    }

    /** With the dial keyboard on, amounts come from the watch's dial pad. */
    void dialled() throws Exception {
        Speller.keypad = d -> new ArrayList<>(List.of(d));
        menu = new MilesMenu(this);
        reply("timer status", "[]");
        open("Finance"); reply("finance show", MONEY); open("Spend");
        is(menu.typing(), true); is(title, "Amount"); is(text, Keypad.CARE);
        menu.dial("250"); is(text, "250_");
        menu.turn(1); menu.click(); is(text, "250_"); // the crown only leads to the dial pad
        menu.dial("*"); is(text, "25_"); menu.twice(); is(text, "2_"); menu.dial("**"); is(text, Keypad.CARE);
        menu.dial("#"); is(menu.typing(), false); is(title, "Spend"); menu.click(); // nothing typed: back, and in again
        menu.dial("##100"); is(text, "100_"); menu.dial("123456"); has(text, "not added"); is(title, "Amount 100");
        menu.dial("#50"); is(text, "100.50_"); menu.dial("#");
        is(menu.typing(), false);
        reply("finance categories", "[{\"id\":\"c1\",\"name\":\"Food\",\"type\":\"expense\"}]");
        menu.click(); open("Cash"); is(title, "Spend 100.50?");
        menu.click(); is(asked, "finance spend 100.50 --category c1 --account a2");
        Speller.keypad = null;
    }

    public static void main(String[] a) throws Exception {
        MilesMenuTest t = new MilesMenuTest();
        try { t.run(); } catch (Throwable e) { System.out.println("at: " + t.title + " | " + t.text + " | asked " + t.asked); throw e; }
        Amount m = new Amount();
        for (int i = 0; i < 3; i++) m.click();
        is(m.text(), "100"); is(m.valid(), true);
        m.turn(-1); is(m.click(), true); // next is one turn back
        m.turn(-1); m.click(); is(m.text(), "10"); // delete is two back
        m.click(); m.back(); is(m.text(), "1"); m.restore(); is(m.text(), "100");
        new MilesMenuTest().dialled();
        System.out.println("Miles menu tests passed");
    }
}
