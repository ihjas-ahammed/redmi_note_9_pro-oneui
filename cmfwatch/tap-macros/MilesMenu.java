package dev.local.macros;

import java.util.*;
import org.json.*;

/**
 * What dial 11 shows: the running task, routines, projects, goals and money from Miles. Every screen is a list: turn moves, click does what
 * the card says, back leaves. Only screens and texts are here, no Android; MilesMode asks Miles and shows the cards. One thread only.
 */
final class MilesMenu {
    interface Got { void with(JSONObject answer) throws JSONException; }
    interface Host {
        void card(String title, String text, boolean now);
        /** Runs a Miles command. Afterwards calls answered() or failed(). */
        void ask(String... command);
        Speller.Guess words();
        void typed(String text);
        /** What was picked before, the latest first. */
        List<String> recent(String list);
        void picked(String list, String name);
        long now();
    }

    private static final class Row {
        final String title, text;
        final Runnable click;
        String key; // tells it apart when the screen is filled again
        Row(String title, String text, Runnable click) { this.title = key = title; this.text = text; this.click = click; }
        Row key(String id) { key = id; return this; }
    }
    private static final class Page {
        List<Row> rows = new ArrayList<>();
        int at;
        Runnable load; // fills it again when you come back to it
        private String keep;

        /** Empties it to be filled again; show() then goes back to the row you were on. */
        void fresh() {
            keep = at < rows.size() ? rows.get(at).key : null;
            rows = new ArrayList<>();
        }
        void settle() {
            for (int i = 0; keep != null && i < rows.size(); i++) if (rows.get(i).key.equals(keep)) at = i;
            keep = null;
            at = Math.max(0, Math.min(at, rows.size() - 1));
        }
    }

    private final Host host;
    private final Deque<Page> pages = new ArrayDeque<>();
    private final Page home = new Page();
    private final Deque<String[]> done = new ArrayDeque<>(); // {undo id, what}, the latest first
    private boolean busy, saving, turned, known; // known: whether a task runs
    private Got then;
    private String doing;      // what a write in progress is called
    private String running, runningName; // the task whose timer runs
    private long since, shownAt;
    private String shown = "";
    private volatile Speller speller;   // the next step
    private Amount amount;
    private Runnable send;     // when what is typed is ready

    MilesMenu(Host host) {
        this.host = host;
        pages.push(home);
        home.load = this::home;
        home();
    }

    // ---- the crown

    boolean typing() { return speller != null || amount != null; }

    void turn(int steps) {
        turned = true;
        if (speller != null) { if (speller.turn(steps)) write(false); return; }
        if (amount != null) { if (!amount.dialled) { amount.turn(steps); write(false); } return; }
        Page p = pages.peek();
        if (busy && p != home || p.rows.isEmpty()) return;
        p.at = Math.floorMod(p.at + steps, p.rows.size());
        show(false);
    }

    void dial(String digits) {
        if (amount != null) {
            if (!amount.dial(digits)) card("Amount " + amount.text(), digits + " not added: 7 digits and 2 decimals at most", true);
            else if (Keypad.sends(digits)) send.run();
            else write(true);
            return;
        }
        if (speller == null) return;
        if (speller.dial(digits) == Speller.Did.SEND) send.run(); else write(true);
    }

    void click() {
        if (speller != null) {
            switch (speller.click()) {
                case SEND: send.run(); break;
                case LEAVE: stopTyping(); break;
                case NOTHING: break;
                default: write(true);
            }
            return;
        }
        if (amount != null) { if (amount.dialled) return; if (amount.click()) send.run(); else write(true); return; }
        Page p = pages.peek();
        if (saving || busy && p != home) return;
        if (p.rows.isEmpty()) p.load.run(); // it could not be loaded
        else { forget(); p.rows.get(p.at).click.run(); }
    }

    /** Double click. True when it left a screen. */
    boolean twice() {
        if (speller != null) { if (speller.back()) write(true); else stopTyping(); return false; }
        if (amount != null) { if (amount.back()) write(true); else stopTyping(); return false; }
        return !back();
    }

    /** The double click was the start of a hold after all. */
    void notTwice() { if (speller != null) speller.restore(); if (amount != null) amount.restore(); }

    /** While typing it is send or next, else back. True when there is nothing to go back to. */
    boolean hold() {
        if (typing()) { send.run(); return false; }
        return back();
    }

    /** True on the first screen. */
    private boolean back() {
        if (saving) return false; // Miles is writing: wait for its answer
        if (pages.size() == 1) return true;
        forget();
        pages.pop();
        Page p = pages.peek();
        show(true);
        if (p.load != null) p.load.run();
        return false;
    }

    private void stopTyping() { speller = null; amount = null; send = null; show(true); }

    private void write(boolean now) {
        if (speller != null) card(speller.title("Next step"), speller.help("Next step", "hold saves"), now);
        else if (amount.dialled) card("Amount", amount.text().isEmpty() ? Keypad.CARE : amount.line(), now);
        else card(amount.line(), "Amount · click adds · hold: next", now);
    }

    private void show(boolean now) {
        Page p = pages.peek();
        if (p.rows.isEmpty()) return;
        p.settle();
        Row r = p.rows.get(p.at);
        if (now && shown.equals(r.title + r.text) && host.now() - shownAt < 8000) return; // still on the watch
        card(r.title, r.text, now);
    }
    private void card(String title, String text, boolean now) {
        shown = title + text;
        shownAt = host.now();
        host.card(title, text, now);
    }

    // ---- Miles

    private void read(Got got, String... command) { busy = true; then = got; host.ask(command); }

    /** Reads for a page. The answer is dropped if you have left it. */
    private void fill(Page p, Got got, String... command) { read(a -> { if (pages.peek() == p) got.with(a); }, command); }

    private void change(String what, Got got, String... command) { saving = true; doing = what; read(got, command); }

    /** An answer on its way is not wanted any more. */
    private void forget() { busy = false; then = null; }

    /** Whether an answer is still wanted. Late ones of a screen you left are not. */
    boolean waiting() { return busy; }
    /** Whether there is nothing to look at until it comes. */
    boolean blank() { return busy && (saving || pages.peek() != home); }

    void answered(JSONObject a) {
        Got got = then;
        if (saving && !a.optString("undo").isEmpty() && !doing.isEmpty()) done.push(new String[]{a.optString("undo"), doing});
        forget();
        saving = false;
        try { if (got != null) got.with(a); }
        catch (JSONException e) { card("Miles", "Its answer was not understood", true); }
    }

    /** unsure: no answer came, so a change may still have been made. */
    void failed(String why, boolean unsure) {
        boolean write = saving;
        forget();
        saving = false;
        card(write && unsure ? "Not sure it worked" : "Not done", write && unsure ? "Look before you try again. " + why : why + (pages.peek().rows.isEmpty() ? " · click tries again" : ""), true);
    }

    private static List<JSONObject> list(JSONArray a) {
        List<JSONObject> out = new ArrayList<>();
        for (int i = 0; a != null && i < a.length(); i++) if (a.optJSONObject(i) != null) out.add(a.optJSONObject(i));
        return out;
    }
    private static JSONObject data(JSONObject answer) {
        JSONObject o = answer.optJSONObject("data");
        return o == null ? new JSONObject() : o;
    }
    static String number(double v) { return v == Math.rint(v) ? String.format(Locale.ROOT, "%,d", (long) v) : String.format(Locale.ROOT, "%,.2f", v); }
    static String time(double minutes) { int m = (int) Math.round(minutes); return m < 60 ? m + "m" : m / 60 + "h" + (m % 60 == 0 ? "" : " " + m % 60 + "m"); }

    /** The last row of a screen, one turn back from its first: takes the latest change made here back. */
    private void undoRow(Page p) {
        if (done.isEmpty()) return;
        String[] last = done.peek();
        p.rows.add(new Row("Undo", last[1] + " · click takes it back", () -> change("", a -> {
            done.pop();
            p.at = 0;
            p.fresh();
            p.keep = null;
            if (last[1].startsWith("Start") || last[1].startsWith("Stop")) known = false;
            p.load.run();
        }, "undo", last[0])));
    }

    private Page open(Runnable load) {
        Page p = new Page();
        p.load = load;
        pages.push(p);
        return p;
    }

    // ---- first screen

    private void home() {
        homeRows();
        show(true);
        fill(home, a -> {
            timers(a.optJSONArray("data"));
            homeRows();
            if (!turned && running != null) { home.at = 0; home.keep = null; }
            turned = true; // only when 11 was just dialled
            show(true);
        }, "timer", "status");
    }

    private void homeRows() {
        home.fresh();
        if (running != null) {
            String id = running;
            home.rows.add(new Row(runningName, "Running · " + elapsed() + " · click opens it", () -> task(id)));
        }
        home.rows.add(new Row("Routine", "Daily tasks · click opens", () -> tasks("--daily")));
        home.rows.add(new Row("Projects", "Project tasks · click opens", () -> tasks("--projects")));
        home.rows.add(new Row("Goals", "Today, week and month · click opens", this::goals));
        home.rows.add(new Row("Finance", "Balance, limits, spend · click opens", this::finance));
    }

    private void timers(JSONArray all) {
        known = true;
        running = null;
        for (JSONObject t : list(all)) if (t.optBoolean("running")) {
            running = t.optString("task_id");
            runningName = t.optString("task", "Task");
            since = host.now() - t.optLong("minutes") * 60000L;
        }
    }
    private String elapsed() { return time((host.now() - since) / 60000); }

    // ---- tasks

    private void tasks(String kind) {
        Page p = open(null);
        p.load = () -> fill(p, a -> {
            List<JSONObject> all = list(a.optJSONArray("data"));
            all.sort(Comparator.comparing(t -> t.optBoolean("done"))); // open ones first
            p.fresh();
            for (JSONObject t : all) {
                String id = t.optString("id"), steps = t.optInt("steps_total") > 0 ? " · " + number(t.optDouble("steps_done")) + "/" + t.optInt("steps_total") : "";
                p.rows.add(new Row(t.optString("name"), (p.rows.size() + 1) + "/" + all.size() + (id.equals(running) ? " · running" : t.optBoolean("done") ? " · done" : "")
                        + steps + " · " + t.optString("line"), () -> task(id)).key(id));
            }
            if (all.isEmpty()) p.rows.add(new Row("Nothing open", "Hold to go back", () -> {}));
            undoRow(p);
            show(true);
        }, "tasks", "list", kind);
        p.load.run();
    }

    private void task(String id) {
        Page p = open(null);
        p.load = () -> {
            if (known) fill(p, a -> taskRows(p, data(a)), "tasks", "show", id);
            else fill(p, a -> { timers(a.optJSONArray("data")); p.load.run(); }, "timer", "status");
        };
        p.load.run();
    }

    /** The step that Miles' floating button would check: the first open one, the deepest first. Notes do not count. */
    static JSONObject current(JSONArray steps) {
        for (JSONObject s : list(steps)) {
            if (s.optBoolean("info")) continue;
            JSONObject inside = current(s.optJSONArray("steps"));
            if (inside != null) return inside;
            if (!s.optBoolean("done")) return s;
        }
        return null;
    }

    private void taskRows(Page p, JSONObject t) {
        String id = t.optString("id"), name = t.optString("name");
        boolean runs = id.equals(running), over = t.optBoolean("done");
        JSONObject step = current(t.optJSONArray("steps"));
        String count = t.optInt("steps_total") > 0 ? number(t.optDouble("steps_done")) + "/" + t.optInt("steps_total") + " · " : "";
        p.rows = new ArrayList<>();
        p.at = 0;
        Row start = new Row("Start", name + " · " + count + (running == null || runs ? "click starts it" : "stops " + runningName), () -> start(p, t));
        Row stop = new Row("Stop", name + " · " + elapsed() + " · click stops and logs it", () -> stop(p, id, name, a -> taskRows(p, t)));
        if (!runs && (!over || t.optBoolean("daily"))) p.rows.add(start);
        if (runs && over) p.rows.add(stop);
        if (step != null) {
            String now = step.optString("name");
            p.rows.add(new Row(now, "Step " + count + "click checks it · " + name, () ->
                    change("Checked " + now, a -> { taskRows(p, data(a)); if (!runs) select(p, 1); show(true); }, "tasks", "check", id, step.optString("id"))));
        }
        if (step == null && !over) p.rows.add(new Row("Finish", name + " · click checks it" + (runs ? " and stops" : ""), () ->
                change("Finished " + name, a -> { if (runs) stop(p, id, name, b -> taskRows(p, data(a))); else { taskRows(p, data(a)); show(true); } }, "tasks", "check", id)));
        if (!over || step != null) p.rows.add(new Row("Add next step", step == null ? name + " · click to type" : "And check " + step.optString("name"), () -> addStep(p, id, step)));
        if (runs && !over) p.rows.add(stop);
        if (p.rows.isEmpty()) p.rows.add(new Row(name, "Done", () -> {}));
        undoRow(p);
        show(true);
    }

    private static void select(Page p, int at) { if (at < p.rows.size()) p.at = at; }

    private void start(Page p, JSONObject t) {
        change("Started " + t.optString("name"), a -> { timers(a.optJSONArray("data")); taskRows(p, t); }, "timer", "start", t.optString("id"));
    }

    private void stop(Page p, String id, String name, Got after) {
        change("Stopped " + name, a -> {
            running = null;
            after.with(a);
            card("Stopped", name + (list(data(a).optJSONArray("logged")).isEmpty() ? " · under a minute, not logged" : " · time logged"), true);
        }, "timer", "stop", id);
    }

    private void addStep(Page p, String id, JSONObject step) {
        speller = new Speller(host.words(), "", "leave");
        send = () -> {
            String text = speller.text().trim();
            if (text.isEmpty()) { stopTyping(); return; }
            host.typed(text);
            speller = null;
            send = null;
            change((step == null ? "" : "Checked " + step.optString("name") + ", ") + "added " + text, a -> taskRows(p, data(a)), "steps", "next", id, text);
        };
        write(true);
    }

    // ---- goals

    private void goals() {
        Page p = open(null);
        p.load = () -> fill(p, a -> goalRows(p, data(a)), "goals", "list");
        p.load.run();
    }

    private void goalRows(Page p, JSONObject all) {
        String[][] scopes = {{"daily", "Today"}, {"weekly", "Week"}, {"monthly", "Month"}};
        p.fresh();
        for (boolean over : new boolean[]{false, true}) for (String[] scope : scopes) for (JSONObject g : list(all.optJSONArray(scope[0])))
            if (g.optBoolean("done") == over) p.rows.add(goal(p, g, scope[1]).key(g.optString("id")));
        if (p.rows.isEmpty()) p.rows.add(new Row("No goals", "Add them in Miles. Hold to go back", () -> {}));
        undoRow(p);
        show(true);
    }

    private Row goal(Page p, JSONObject g, String when) {
        String id = g.optString("id"), title = g.optString("title"), kind = g.optString("kind");
        boolean over = g.optBoolean("done");
        String text = when + (over ? " · done" : "");
        JSONArray items = g.optJSONArray("items");
        if (kind.equals("time")) text += " · " + time(g.optDouble("minutes", 0)) + " of " + time(g.optDouble("target_minutes", 0));
        if (kind.equals("count")) text += " · " + number(g.optDouble("value", 0)) + "/" + number(g.optDouble("target", 0));
        if (items != null && items.length() > 0) {
            int ticked = 0;
            for (JSONObject i : list(items)) if (i.optBoolean("done")) ticked++;
            return new Row(title, text + " · " + ticked + "/" + items.length() + " items · click opens", () -> items(id, title, kind));
        }
        if (kind.equals("time")) return new Row(title, text + " · click opens its task", () -> goalTask(p, id));
        if (kind.equals("count")) return new Row(title, text + " · click: +1", () -> change("+1 " + title, a -> p.load.run(), "goals", "progress", id, "+1"));
        return new Row(title, text + (over ? " · click unchecks" : " · click checks it"), () -> tick(p, over, title, id));
    }

    private void tick(Page p, boolean over, String title, String... which) {
        List<String> c = new ArrayList<>(List.of("goals", over ? "uncheck" : "check"));
        c.addAll(List.of(which));
        change((over ? "Unchecked " : "Checked ") + title, a -> p.load.run(), c.toArray(new String[0]));
    }

    private void items(String id, String title, String kind) {
        Page p = open(null);
        p.load = () -> fill(p, a -> {
            JSONObject g = data(a);
            p.fresh();
            for (JSONObject i : list(g.optJSONArray("items"))) {
                boolean over = i.optBoolean("done");
                p.rows.add(new Row(i.optString("title"), (over ? "Done · click unchecks · " : "Click checks it · ") + title, () -> tick(p, over, i.optString("title"), id, i.optString("id"))).key(i.optString("id")));
            }
            if (kind.equals("time")) p.rows.add(new Row("Its task", "Click opens it · " + title, () -> goalTask(p, id)));
            else if (kind.equals("count")) p.rows.add(new Row("Count +1", number(g.optDouble("value", 0)) + "/" + number(g.optDouble("target", 0)) + " · " + title, () ->
                    change("+1 " + title, b -> p.load.run(), "goals", "progress", id, "+1")));
            else p.rows.add(new Row("Whole goal", (g.optBoolean("done") ? "Done · click unchecks · " : "Click checks it · ") + title, () -> tick(p, g.optBoolean("done"), title, id)));
            undoRow(p);
            show(true);
        }, "goals", "show", id);
        p.load.run();
    }

    /** A time goal is reached by its task's time, so go there to start it. */
    private void goalTask(Page p, String id) {
        fill(p, a -> {
            for (JSONObject t : list(data(a).optJSONArray("tasks"))) {
                String link = t.optString("link");
                if (link.contains("|")) { task(link.split("\\|")[1]); return; }
            }
            card("No task linked", "Pick one under Routine or Projects", true);
        }, "goals", "show", id);
    }

    // ---- money

    private List<JSONObject> accounts = new ArrayList<>();

    private void finance() {
        Page p = open(null);
        p.load = () -> loadFinance(p, false);
        p.load.run();
    }

    private void loadFinance(Page p, boolean quiet) {
        fill(p, a -> {
            JSONObject f = data(a), limits = f.optJSONObject("limits"), month = f.optJSONObject("this_month");
            accounts = list(f.optJSONArray("accounts"));
            StringJoiner each = new StringJoiner(" · ");
            for (JSONObject x : accounts) each.add(x.optString("name") + " " + number(x.optDouble("balance", 0)));
            p.fresh();
            p.rows.add(new Row("Balance " + number(f.optDouble("total", 0)), each.toString(), () -> balances()));
            p.rows.add(new Row("Spend", "Log an expense · click", () -> money(p, "spend")));
            p.rows.add(new Row("Income", "Log money in · click", () -> money(p, "income")));
            String[][] spans = {{"day", "Today"}, {"week", "Week"}, {"month", "Month"}};
            for (String[] s : spans) {
                JSONObject l = limits == null ? null : limits.optJSONObject(s[0]);
                if (l == null) continue;
                double spent = l.optDouble("spent", 0), left = l.optDouble("limit", Double.NaN) - spent;
                p.rows.add(Double.isNaN(left) ? new Row(s[1], "Spent " + number(spent) + " · no limit", () -> {})
                        : new Row(s[1] + ": " + number(Math.abs(left)) + (left < 0 ? " over" : " left"), "Spent " + number(spent) + " of " + number(l.optDouble("limit")), () -> {}));
            }
            if (month != null) p.rows.add(new Row("This month", "In " + number(month.optDouble("income", 0)) + " · out " + number(month.optDouble("expense", 0)), () -> {}));
            p.rows.add(new Row("Recent", "Last 10 entries · click opens", this::recent));
            undoRow(p);
            if (!quiet) show(true);
        }, "finance", "show");
    }

    private void balances() {
        Page p = open(null);
        for (JSONObject x : accounts) p.rows.add(new Row(x.optString("name"), number(x.optDouble("balance", 0)) + " · " + x.optString("type"), () -> {}));
        if (p.rows.isEmpty()) p.rows.add(new Row("No accounts", "Add one in Miles", () -> {}));
        show(true);
    }

    private void recent() {
        Page p = open(null);
        p.load = () -> fill(p, a -> {
            p.fresh();
            for (JSONObject t : list(data(a).optJSONArray("transactions"))) {
                String note = t.optString("note");
                p.rows.add(new Row((t.optString("type").equals("income") ? "+" : "-") + number(t.optDouble("amount", 0)) + " " + t.optString("category"),
                        t.optString("at") + " · " + t.optString("account") + (note.isEmpty() ? "" : " · " + note), () -> {}));
            }
            if (p.rows.isEmpty()) p.rows.add(new Row("Nothing yet", "Hold to go back", () -> {}));
            show(true);
        }, "finance", "list", "--limit", "10");
        p.load.run();
    }

    /** Amount, category, account if there are several, then one click to log it. */
    private void money(Page from, String kind) {
        amount = new Amount();
        send = () -> {
            if (amount.text().isEmpty()) { stopTyping(); return; }
            if (!amount.valid()) { write(true); return; }
            String sum = amount.text();
            amount = null;
            send = null;
            Page p = open(null);
            p.load = () -> fill(p, a -> {
                List<JSONObject> fit = new ArrayList<>();
                for (JSONObject c : list(a.optJSONArray("data"))) if (c.optString("type").equals(kind.equals("income") ? "income" : "expense")) fit.add(c);
                choose(p, kind, fit, sum + " for · click picks", c -> account(from, kind, sum, c));
            }, "finance", "categories");
            p.load.run();
        };
        write(true);
    }

    private interface Pick { void of(JSONObject one); }

    private void choose(Page p, String list, List<JSONObject> all, String text, Pick pick) {
        List<String> before = host.recent(list);
        all.sort(Comparator.comparingInt(x -> before.contains(x.optString("name")) ? before.indexOf(x.optString("name")) : 99));
        p.rows = new ArrayList<>();
        for (JSONObject x : all) p.rows.add(new Row(x.optString("name"), (p.rows.size() + 1) + "/" + all.size() + " · " + text, () -> pick.of(x)));
        if (all.isEmpty()) p.rows.add(new Row("Nothing to pick", "Add one in Miles", () -> {}));
        show(true);
    }

    private void account(Page from, String kind, String sum, JSONObject category) {
        if (accounts.size() == 1) { confirm(from, kind, sum, category, accounts.get(0)); return; }
        choose(open(null), "account", new ArrayList<>(accounts), sum + " " + category.optString("name") + (kind.equals("income") ? " into" : " from") + " · click picks",
                x -> confirm(from, kind, sum, category, x));
    }

    private void confirm(Page from, String kind, String sum, JSONObject category, JSONObject account) {
        Page p = open(null);
        String what = (kind.equals("income") ? "Income " : "Spend ") + sum, where = category.optString("name") + " · " + account.optString("name");
        p.rows.add(new Row(what + "?", where + " · click logs it · hold: back", () -> change(what, a -> {
            host.picked(kind, category.optString("name"));
            host.picked("account", account.optString("name"));
            while (pages.peek() != from) pages.pop();
            from.at = 0;
            card("Logged " + sum, category.optString("name") + " · " + account.optString("name") + " now " + number(data(a).optDouble("balance", 0)), true);
            loadFinance(from, true);
        }, "finance", kind, sum, "--category", category.optString("id"), "--account", account.optString("id"))));
        show(true);
    }
}
