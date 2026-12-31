package dev.local.macros;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.UiAutomation;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.io.*;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Root helper for watch scroll mode: keeps a list of everything that can be pressed on the screen, moves a
 * selection through it and clicks it. The list is read in the background when the screen changes, so a turn
 * of the crown only moves an index. Serves Tap Macros alone over a local socket and exits with it.
 * Requests: "move N", "click", "quit". Reply: position TAB count TAB kind TAB label (position 0 = message).
 * With a text box and its keyboard open the reply is "T" TAB name TAB text in base64 (and TAB "numbers" if it takes only those), and these work:
 * "set TEXT" (base64), "send", "hide" and "check", answered with "K" while the box is still there.
 * "pause", "resume" and "end" press those buttons of whatever is recording, "rec" answers "R", 1 while the app in
 * front records, and "note" sends a finished voice clip to a WhatsApp chat.
 * "chats" opens WhatsApp's list, "find" its search, and "one" is a dial of 1: search, message box, or what can be done with
 * the message clicked last.
 * On the home screen the reply to "move" and "click" is "H", since the app offers a list of apps instead;
 * "home" answers "H" or "N".
 */
public final class ScreenCursor {
    static final String SOCKET = "tapmacros_cursor";
    static final int MAX = 400, LONGEST = 300;

    static final class Item {
        AccessibilityNodeInfo node;
        String label = "", kind = "Button", source = "", state = "";
        boolean under; // named after the heading above it
        int key; // Android key for Back and Home
        final Rect box = new Rect();
        String text() { return state.isEmpty() ? label : label + " (" + state + ")"; }
    }
    private static final class Words {
        final String text; final Rect box;
        Words(String text, Rect box) { this.text = text; this.box = box; }
    }

    private final UiAutomation ui;
    private final Object scanLock = new Object();
    private final Object signal = new Object();
    private volatile long lastEvent, lastCommand;
    private volatile boolean dirty = true, windowChanged = true, replacing;
    private long scannedAt; // guarded by this, like everything below
    private List<Item> items = new ArrayList<>();
    private Item current;
    private int index = -1, windowId = -1;
    // Which part of the list belongs to the page: items before head and the last tail ones stay put.
    private int head, tail = 2, start;
    private String view = "";
    private String home = "none";     // the launcher's package
    private volatile boolean atHome;  // it is in front

    /** Only one of these can exist, so wait a little for another mode's helper to go. */
    static UiAutomation connect() throws Exception {
        HandlerThread callbacks = new HandlerThread("cursor");
        callbacks.start();
        for (int i = 0; ; i++) {
            Object connection = Class.forName("android.app.UiAutomationConnection").getConstructor().newInstance();
            UiAutomation ui = UiAutomation.class.getConstructor(Looper.class, Class.forName("android.app.IUiAutomationConnection"))
                    .newInstance(callbacks.getLooper(), connection);
            try {
                UiAutomation.class.getMethod("connect", int.class).invoke(ui, UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES);
                return ui;
            } catch (java.lang.reflect.InvocationTargetException e) {
                if (i == 8) throw e;
                Thread.sleep(300);
            }
        }
    }

    private ScreenCursor() throws Exception {
        ui = connect();
        AccessibilityServiceInfo info = ui.getServiceInfo();
        info.flags |= AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS | AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
                | AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS;
        info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED | AccessibilityEvent.TYPE_WINDOWS_CHANGED
                | AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED | AccessibilityEvent.TYPE_VIEW_SCROLLED;
        info.notificationTimeout = 0;
        ui.setServiceInfo(info);
        ui.setOnAccessibilityEventListener(e -> {
            // Our own notifications are not a screen change.
            if ("com.android.systemui".contentEquals(e.getPackageName() == null ? "" : e.getPackageName())
                    && e.getEventType() == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) return;
            lastEvent = SystemClock.uptimeMillis();
            if (e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) windowChanged = true;
            dirty = true;
            synchronized (signal) { signal.notifyAll(); }
        });
        Thread.sleep(250);
    }

    public static void main(String[] args) throws Exception {
        ScreenCursor c = new ScreenCursor();
        try {
            if (args.length == 2 && args[0].equals("asktest")) c.askTest(args[1]);
            else if (args.length == 2 && args[0].equals("onetest")) c.oneTest(args[1]);
            else if (args.length == 2 && args[0].equals("boxtest")) { // does the open page's box with this name take only numbers?
                c.refresh();
                for (Item it : new ArrayList<>(c.items)) if (it.kind.equals("Text box")) {
                    System.out.println("box: " + it.label);
                    if (it.label.startsWith(args[1])) { String[] p = c.press(it, "").split("\t", -1); System.out.println(p[0] + " | " + p[1] + " | numbers: " + (p.length > 3)); break; }
                }
            }
            else if (args.length == 2 && args[0].equals("claudetest")) c.claudeTest(args[1]);
            else if (args.length > 0 && args[0].equals("tree")) {
                c.settle(300, 3000);
                for (AccessibilityWindowInfo w : c.ui.getWindows()) {
                    AccessibilityNodeInfo root = w.getRoot(PREFETCH);
                    System.out.println("== window " + w.getType() + " " + (root == null ? "" : root.getPackageName()) + (w.isActive() ? " active" : ""));
                    if (root != null && w.getType() == AccessibilityWindowInfo.TYPE_APPLICATION) c.tree(root, 0, args.length > 1 ? Integer.parseInt(args[1]) : 30);
                }
            }
            else if (args.length > 0 && args[0].equals("test")) c.test(args.length > 1);
            else { if (args.length > 1) c.home = args[1]; c.serve(Integer.parseInt(args[0])); }
        } catch (Exception e) {
            e.printStackTrace(); // the exit below would swallow it
        } finally {
            try { UiAutomation.class.getMethod("disconnect").invoke(c.ui); } catch (Exception ignored) {}
            System.exit(0);
        }
    }

    /** Checks that WhatsApp asks before sharing, and names the right chat. Only the AI chat: others might send without asking. Always cancels. No names printed. */
    private void askTest(String clip) throws Exception {
        String xml = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(WhatsApp.SHORTCUTS)), java.nio.charset.StandardCharsets.UTF_8);
        for (String kind : new String[]{"bot"}) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("<shortcut id=\"([0-9-]+@" + kind + ")\"[^>]* title=\"([^\"&]+)\"").matcher(xml);
            if (!m.find()) { System.out.println(kind + ": none"); continue; }
            String name = m.group(2).trim();
            System.out.println(kind + ": chats with this name " + WhatsApp.addresses(xml, name).size());
            Root.sh("am start -W -n dev.local.macros/.MilesShare --es clip " + clip + " --es jid " + m.group(1));
            String saw = "no question";
            for (int i = 0; i < 40; i++) {
                Thread.sleep(150);
                AccessibilityNodeInfo root = front();
                if (root == null || !WhatsApp.is(String.valueOf(root.getPackageName()))) continue;
                List<AccessibilityNodeInfo> msg = root.findAccessibilityNodeInfosByViewId("android:id/message");
                if (msg.isEmpty()) continue;
                saw = WhatsApp.confirm(root, name) != null ? "asked, right name" : "asked something else: " + String.valueOf(msg.get(0).getText()).replace(name, "<name>").replaceAll("[0-9]", "9");
                break;
            }
            System.out.println(kind + ": " + saw);
            for (int i = 0; i < 2; i++) { Root.sh("input keyevent 4"); Thread.sleep(500); }
            Root.sh("input keyevent KEYCODE_HOME");
            Thread.sleep(800);
        }
    }

    /** Walks through what a dial of 1 does, only in the chat with this name, which should be the AI's. Never sends. Prints button names, no messages or people. */
    private void oneTest(String chat) throws Exception {
        Thread reader = new Thread(this::keepFresh, "screen");
        reader.setDaemon(true);
        reader.start();
        say("chats", handle("chats"));
        if (!shows("list")) return;
        for (int i = 0; i < 25; i++) handle("move 2");
        say("far down, search in the list: " + (first("Search") != null), "");
        say("1", handle("one"));
        put(chat);
        Thread.sleep(1500);
        say("typed", send());
        Item row = null;
        synchronized (this) { for (Item it : items) if (it.kind.equals("Chat") && it.label.equals(chat) && row == null) row = it; }
        if (row == null) { System.out.println("no such chat"); return; }
        say("open", press(row, ""));
        if (!isChat() || !WhatsApp.title(front()).equals(chat)) { System.out.println("not that chat"); return; }
        for (int i = 0; i < 6; i++) handle("move -3");
        say("1 after scrolling up", handle("one"));
        say("hide", handle("hide"));
        for (String step : new String[]{"Forward", WhatsApp.SHARE}) {
            Item message = null;
            for (int i = 0; i < 12 && message == null; i++) { // one of your own, which can be forwarded
                synchronized (this) { for (Item it : items) if (it.kind.equals("Message") && it.label.startsWith("You: ")) message = it; }
                if (message == null) page(true);
            }
            if (message == null) { System.out.println("no message of yours"); return; }
            synchronized (this) { current = message; index = items.indexOf(message); }
            say("click", handle("click"));
            say("1 for actions", handle("one"));
            if (!shows("actions")) return;
            StringBuilder all = new StringBuilder();
            Item want = null;
            for (Item it : items) { all.append(" / ").append(it.label); if (it.label.startsWith(step)) want = it; }
            System.out.println("   actions:" + all);
            if (want == null) { System.out.println("no " + step); handle("back"); continue; }
            String reply = press(want, "");
            for (int i = 0; i < 10 && step.equals("Forward") && !shows("pick"); i++) { Thread.sleep(150); reply = handle("move 0"); }
            say(step, reply);
            AccessibilityNodeInfo root = front();
            System.out.println("   in " + (root == null ? "nothing" : root.getPackageName()) + ", Claude is number " + (1 + pick(labels(), ".*claude.*")));
            if (shows("pick")) { // chooses yourself or the AI, then leaves without sending
                Item who = null;
                synchronized (this) { for (Item it : items) if (it.kind.equals("Chat") && (it.label.endsWith("(You)") || it.label.equals(chat))) who = it; }
                if (who == null) System.out.println("   neither you nor the AI on this page");
                else say("   chosen", press(who, ""));
            }
            for (int i = 0; i < 4 && !isChat(); i++) handle("back");
            say("   left", "");
        }
    }
    /** Walks through 663 in the session with this name. Sends nothing and attaches nothing; prints how much it read, not what. */
    private void claudeTest(String name) throws Exception {
        Thread reader = new Thread(this::keepFresh, "screen");
        reader.setDaemon(true);
        reader.start();
        long t = SystemClock.uptimeMillis();
        say("sessions, " , handle("sessions"));
        System.out.println("   took " + (SystemClock.uptimeMillis() - t) + " ms");
        for (Item it : items) System.out.println("   " + it.kind + " | " + it.state);
        Item row = null;
        synchronized (this) { for (Item it : items) if (it.kind.equals("Session") && it.label.equals(name)) row = it; }
        if (row == null) { System.out.println("no such session here"); return; }
        say("open", press(row, ""));
        for (Item it : items) System.out.println("   " + it.kind + " | " + it.label);
        t = SystemClock.uptimeMillis();
        String out = press(first("Read"), "");
        System.out.println("output: " + out.substring(0, 1) + ", " + (out.startsWith("P") ? new String(Base64.getDecoder().decode(out.substring(2)), "UTF-8").length() + " letters" : out) + ", " + (SystemClock.uptimeMillis() - t) + " ms");
        List<String[]> talk = new ArrayList<>();
        for (int i = 0; i < 6; i++) { // do pages read upwards join up?
            List<String[]> now = Claude.talk(Claude.bits(front())), all = Claude.join(now, talk);
            System.out.println("   up " + i + ": " + now.size() + " pieces, shared with below " + (now.size() + talk.size() - all.size()) + ", all " + all.size());
            talk = all;
            if (!scroll(false)) break;
            Thread.sleep(80);
            settle(80, 500);
        }
        for (int i = 0; i < 10 && scroll(true); i++) Thread.sleep(60);
        refresh();
        String box = handle("one");
        say("1", box);
        if (box.startsWith("T") && box.endsWith("\t")) { // empty: one word in and out again
            put("test");
            Thread.sleep(700);
            Item send = sendButton(box());
            System.out.println("   typed " + (typing(box()).endsWith("\t" + Base64.getEncoder().encodeToString("test".getBytes()))) + ", send button: " + (send == null ? "none" : send.label));
            if (send == null) for (Item it : buttons()) System.out.println("      " + it.label.substring(0, Math.min(25, it.label.length())) + " " + it.box.toShortString());
            put("");
            System.out.println("   cleared " + typing(box()).endsWith("\t"));
        }
        say("hide", handle("hide"));
        t = SystemClock.uptimeMillis();
        say("attach", press(first("Attach"), "no attach"));
        System.out.println("   took " + (SystemClock.uptimeMillis() - t) + " ms, in " + (front() == null ? "" : front().getPackageName()));
        if (!shows("files")) { for (Item it : items) System.out.println("   " + it.kind + " | " + it.label); return; }
        say("1 for sdcard", handle("one"));
        Item folder = null;
        for (Item it : items) if (it.label.equals("Download")) folder = it;
        if (folder != null) say("a folder", press(folder, ""));
        for (int i = 0; i < 6 && !shows("session"); i++) handle("back");
        say("left", "");
    }

    private synchronized List<String> labels() {
        List<String> all = new ArrayList<>();
        for (Item it : items) all.add(it.label);
        return all;
    }

    private void say(String step, String reply) {
        java.util.Map<String, Integer> kinds = new java.util.TreeMap<>();
        synchronized (this) { for (Item it : items) kinds.merge(it.kind, 1, Integer::sum); }
        String[] p = reply.split("\t", -1);
        System.out.println(step + " -> " + p[0] + (p[0].equals("T") ? " | " + p[1] : p.length > 2 ? " | " + p[2] : "") + " | page " + view + " " + kinds);
    }

    /** For learning how an app's page is built: every element that says or does something, with the first letters of its text. */
    private void tree(AccessibilityNodeInfo n, int depth, int most) {
        if (depth > 70 || !n.isVisibleToUser()) return;
        String type = String.valueOf(n.getClassName()), id = n.getViewIdResourceName(), t = clean(n.getText()), d = clean(n.getContentDescription()), s = clean(n.getStateDescription());
        String does = (n.isClickable() ? "C" : "") + (n.isLongClickable() ? "L" : "") + (n.isEditable() ? "E" : "") + (n.isScrollable() ? "S" : "") + (n.isFocusable() ? "f" : "") + (n.isSelected() ? "*" : "") + (n.isEnabled() ? "" : "x") + (n.isHeading() ? "H" : "");
        if (!t.isEmpty() || !d.isEmpty() || !s.isEmpty() || id != null || !does.replace("f", "").isEmpty())
            System.out.println(" ".repeat(Math.min(depth, 30)) + type.substring(type.lastIndexOf('.') + 1) + (id == null ? "" : " #" + id.substring(id.indexOf('/') + 1)) + " " + does
                    + (t.isEmpty() ? "" : " t" + t.length() + "=" + t.substring(0, Math.min(most, t.length()))) + (d.isEmpty() ? "" : " d" + d.length() + "=" + d.substring(0, Math.min(most, d.length())))
                    + (s.isEmpty() ? "" : " s=" + s) + " " + boxOf(n).toShortString());
        for (int i = 0, count = n.getChildCount(); i < count; i++) {
            AccessibilityNodeInfo c = n.getChild(i, PREFETCH);
            if (c != null) tree(c, depth + 1, most);
        }
    }

    /** Timings and where each label came from. Prints labels only when asked to. */
    private void test(boolean labels) throws Exception {
        for (int i = 0; i < 3; i++) {
            long t = SystemClock.elapsedRealtimeNanos();
            refresh();
            System.out.println("scan ms " + (SystemClock.elapsedRealtimeNanos() - t) / 1000000 + " items " + items.size());
        }
        java.util.Map<String, Integer> by = new java.util.TreeMap<>();
        for (Item it : items) by.merge(it.source, 1, Integer::sum);
        System.out.println("labels " + by);
        for (Item it : items) if (labels || it.source.equals("id") || it.source.equals("near") || it.source.equals("place"))
            System.out.println(it.source + " | " + it.kind + " | " + it.text() + " | " + it.box.toShortString());
        long t = SystemClock.elapsedRealtimeNanos();
        for (int i = 0; i < 20 && items.size() > 12; i++) handle("move " + (i < 10 ? 1 : i == 19 ? 0 : -1)); // stays inside: never scrolls
        System.out.println("20 moves ms " + (SystemClock.elapsedRealtimeNanos() - t) / 1000000);
    }

    private void serve(int owner) throws Exception {
        HelperLink.serve(SOCKET, owner, () -> {
            Thread reader = new Thread(this::keepFresh, "screen");
            reader.setDaemon(true);
            reader.start();
        }, line -> {
            lastCommand = SystemClock.uptimeMillis();
            try { return handle(line); }
            catch (Exception e) { e.printStackTrace(); return "0\t0\t\tCould not read the screen"; }
            finally { lastCommand = SystemClock.uptimeMillis(); }
        });
    }

    // ---- keeping the list fresh

    private void keepFresh() {
        while (true) {
            try {
                synchronized (signal) { while (!dirty) signal.wait(); }
                // A new screen is read at once. Small changes only matter while the crown is in use.
                if (!windowChanged && SystemClock.uptimeMillis() - lastCommand > 5000) { Thread.sleep(300); continue; }
                settle(80, 600);
                if (dirty) refresh();
                Thread.sleep(250);
            } catch (InterruptedException e) { return; }
            catch (Exception e) { e.printStackTrace(); SystemClock.sleep(500); }
        }
    }

    /** Waits until the screen has been still for quiet ms, at most max ms. */
    private void settle(long quiet, long max) throws InterruptedException {
        long until = SystemClock.uptimeMillis() + max;
        for (long now; (now = SystemClock.uptimeMillis()) < until && now - lastEvent < quiet; ) Thread.sleep(15);
    }

    private void refresh() {
        synchronized (scanLock) {
            dirty = false;
            boolean moved = windowChanged;
            replacing = moved;
            windowChanged = false;
            List<Item> fresh = new ArrayList<>();
            Shape shape = new Shape();
            int id = scan(fresh, shape);
            synchronized (this) {
                int overlap = 0;
                if (moved || id != windowId) {
                    Set<String> old = new HashSet<>();
                    for (Item it : items) if (it.key == 0) old.add(it.label);
                    for (Item it : fresh) if (it.key == 0 && old.contains(it.label)) overlap++;
                    if (id != windowId || overlap * 3 < fresh.size() - 2) { current = null; index = -1; }
                }
                if (!view.equals(shape.view)) { current = null; index = -1; }
                view = shape.view; head = shape.head; tail = shape.tail; start = shape.start;
                items = fresh;
                windowId = id;
                scannedAt = SystemClock.uptimeMillis();
                if (current != null) {
                    int at = find(fresh, current);
                    if (at >= 0) { index = at; current = fresh.get(at); }
                    else index = Math.min(index, fresh.size() - 1);
                }
            }
            replacing = false;
        }
    }

    private static int find(List<Item> list, Item want) {
        int best = -1;
        long nearest = Long.MAX_VALUE;
        for (int i = 0; i < list.size(); i++) {
            Item it = list.get(i);
            if (it.key != want.key || !it.label.equals(want.label)) continue;
            long d = Math.abs(it.box.centerX() - want.box.centerX()) + Math.abs(it.box.centerY() - want.box.centerY());
            if (d < nearest) { nearest = d; best = i; }
        }
        return best;
    }

    // ---- commands

    private String handle(String command) throws Exception {
        long age;
        synchronized (this) { age = SystemClock.uptimeMillis() - scannedAt; }
        // Turning uses the remembered list unless the screen was replaced or the list has gone stale.
        if (windowChanged) settle(80, 500);
        if (replacing) synchronized (scanLock) { age = 0; } // the new screen is being read right now
        if (windowChanged) refresh();
        else if (dirty && age > 1500) refresh();
        if (command.equals("check")) return box() != null ? "K" : "0\t0\tKeyboard\tclosed";
        if (command.startsWith("set ")) return put(new String(Base64.getDecoder().decode(command.substring(4)), "UTF-8"));
        if (command.equals("send")) return send();
        if (command.equals("chats")) return chats("com.whatsapp") ? move(0) : "0\t0\tNot opened\tWhatsApp";
        if (command.equals("find")) return find("com.whatsapp", true);
        if (command.equals("one")) return one();
        if (command.equals("sessions")) {
            return sessions() ? move(0) : "0\t0\tNot opened\tThe sessions in Claude";
        }
        if (!command.equals("move 0") && !command.equals("rec")) chosen = null;
        if (command.equals("back")) {
            long before = SystemClock.uptimeMillis();
            Root.sh("input keyevent 4");
            while (lastEvent < before && SystemClock.uptimeMillis() - before < 400) Thread.sleep(10);
            settle(100, 700);
            refresh();
            AccessibilityNodeInfo open = box();
            return open != null ? typing(open) : atHome ? "H" : move(0);
        }
        if (command.equals("hide")) {
            hideKeyboard();
            refresh();
            return move(0);
        }
        if (command.equals("home")) return atHome ? "H" : "N";
        if (command.equals("rec")) return "R\t" + (recording() ? 1 : 0);
        if (command.startsWith("note ")) {
            String[] p = command.split(" ");
            return note(p[1], new String(java.util.Base64.getDecoder().decode(p[2]), java.nio.charset.StandardCharsets.UTF_8));
        }
        if (command.equals("pause") || command.equals("resume")) return pause(command.equals("pause"));
        if (command.equals("end")) return end();
        AccessibilityNodeInfo box = box();
        if (box != null) return typing(box);
        if (atHome) return "H";
        if (command.equals("click")) return click();
        return move(Integer.parseInt(command.substring(5)));
    }

    private String move(int steps) throws Exception {
        synchronized (this) {
            int n = items.size(), end = n - tail; // the page's own items are head..end
            if (n == 0) return "0\t0\t\tNothing here";
            if (index < 0) return select(Math.floorMod(steps < 0 && start == 0 ? n - 1 : start + Math.max(0, steps - 1), n));
            int target = index + steps;
            boolean page = index >= head && index < end;
            if (steps == 0 || !page || (target >= head && target < end)) return select(Math.floorMod(target, n));
            // A fast spin first stops on the last item, then the next turn scrolls the page.
            int stop = steps > 0 ? end - 1 : head;
            if (index != stop) return select(stop);
        }
        return page(steps > 0);
    }

    private synchronized String select(int i) {
        index = Math.max(0, Math.min(i, items.size() - 1));
        current = items.get(index);
        return (index + 1) + "\t" + items.size() + "\t" + current.kind + "\t" + current.text();
    }

    /** Scrolls the page and selects the first item that was not on it before. */
    private String page(boolean forward) throws Exception {
        Set<String> old = new HashSet<>();
        synchronized (this) { for (Item it : items) old.add(it.label); }
        if (!scroll(forward)) return past(forward);
        Thread.sleep(60);
        settle(90, 700);
        refresh();
        synchronized (this) {
            int end = items.size() - tail;
            for (int i = forward ? head : end - 1; i >= head && i < end; i += forward ? 1 : -1)
                if (!old.contains(items.get(i).label)) return select(i);
        }
        return past(forward);
    }

    /** The page has no more: go on to what follows it, or to what stands before it. */
    private synchronized String past(boolean forward) {
        return select(Math.floorMod(forward ? items.size() - tail : head - 1, items.size()));
    }

    private String click() throws Exception {
        Item it;
        synchronized (this) { it = current; }
        if (it == null) return "0\t0\t\tTurn the crown to pick something first";
        if (it.kind.equals("Message")) { chosen = it; return "0\t0\tChosen, 1 for actions\t" + it.label; }
        if (it.kind.equals("Record")) {
            AccessibilityNodeInfo root = front();
            return "V\t" + java.util.Base64.getEncoder().encodeToString((root == null ? "" : WhatsApp.title(root)).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
        switch (it.kind) { // in Claude and the file picker
            case "Read": return output();
            case "Status": refresh(); return move(0);
            case "Attach": return attach(it);
            case "Place": return card();
            case "File": return choose(it);
        }
        pressed = it;
        if (it.key != 0) Root.sh("input keyevent " + it.key);
        else {
            // Never press something else because the page moved: look the same item up again.
            if (!it.node.refresh() || !it.node.isVisibleToUser() || !boxOf(it.node).equals(it.box)) {
                refresh();
                synchronized (this) {
                    int at = find(items, it);
                    if (at < 0) return "0\t0\t\tNot on the screen any more: " + it.label;
                    it = items.get(at);
                }
            }
            if (!it.node.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                tap(it);
        }
        if (it.kind.equals("Action") && it.label.equals(WhatsApp.SHARE)) {
            Thread.sleep(300);
            Root.sh("am start -n dev.local.macros/.TextShare");
            for (int i = 0; i < 20; i++) {
                Thread.sleep(150);
                AccessibilityNodeInfo root = front();
                String app = root == null ? "" : String.valueOf(root.getPackageName());
                if (app.isEmpty() || WhatsApp.is(app) || app.equals("dev.local.macros")) continue;
                settle(200, 1200);
                synchronized (this) { current = null; index = -1; }
                refresh();
                int claude = pick(labels(), "claude.*");
                return claude < 0 ? move(0) : select(claude);
            }
            return "0\t0\tNot shared\tNo list of apps came up";
        }
        long before = SystemClock.uptimeMillis();
        while (lastEvent < before && SystemClock.uptimeMillis() - before < 250) Thread.sleep(10);
        settle(80, 400);
        refresh();
        if (it.kind.equals("Chat")) { // straight to its newest message
            for (int i = 0; i < 15 && !isChat() && !isPicked(); i++) { Thread.sleep(100); refresh(); }
            if (isChat() || isPicked()) { synchronized (this) { if (!isChat()) { current = null; index = -1; } } return move(0); }
        }
        if (it.kind.equals("Session")) {
            for (int i = 0; i < 25 && !shows("session"); i++) { Thread.sleep(150); refresh(); }
            if (shows("session")) return move(0);
        }
        if (it.kind.equals("Text box") || it.kind.equals("Search") || it.kind.equals("Find")) { // its keyboard takes a moment to come up
            for (int i = 0; i < 18; i++) {
                if (i == 8) focusBox();
                AccessibilityNodeInfo box = box();
                if (box != null) return typing(box);
                Thread.sleep(100);
            }
        }
        synchronized (this) {
            int at = it.key != 0 ? -1 : find(items, it);
            if (at >= 0 && !items.get(at).state.isEmpty()) return "0\t0\tNow " + items.get(at).state + "\t" + it.label;
        }
        return "0\t0\tPressed\t" + it.label;
    }

    // ---- WhatsApp's own ways, for 662, 6621 and a dial of 1

    private Item chosen; // the message clicked last, until the crown turns

    private synchronized boolean shows(String kind) { return view.equals(kind); }
    private synchronized boolean isPicked() { return view.equals("pick") && !items.isEmpty() && items.get(0).kind.equals("Send"); }
    private synchronized Item first(String kind) {
        for (Item it : items) if (it.kind.equals(kind)) return it;
        return null;
    }
    private String press(Item it, String missing) throws Exception {
        if (it == null) return "0\t0\t\t" + missing;
        synchronized (this) { current = it; index = items.indexOf(it); }
        return click();
    }

    /** Its list of chats from the top, wherever it was. */
    private boolean chats(String app) throws Exception {
        String page = Root.sh("cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER " + app + " | tail -1").trim();
        if (!page.startsWith(app + "/")) return false;
        Root.sh("am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -f 0x10008000 -n '" + page + "'");
        for (int i = 0; i < 30; i++) {
            refresh();
            if (shows("list") && first("Search") != null) {
                settle(300, 1500); // it goes on loading, and would close a search opened too early
                refresh();
                if (shows("list")) return true;
            }
            Thread.sleep(150);
        }
        return shows("list");
    }

    /** Back to the top of the open list, the way a second press on the Chats tab does it. */
    private boolean top() throws Exception {
        for (int press = 0; press < 2; press++) { // from another tab the first press only opens the chats
            AccessibilityNodeInfo root = front(), tab = root == null ? null : WhatsApp.chatsTab(root);
            if (tab == null || !tab.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return false;
            for (int i = 0; i < 6; i++) {
                Thread.sleep(150);
                refresh();
                if (shows("list") && first("Search") != null) { settle(120, 800); refresh(); return first("Search") != null; }
            }
        }
        return false;
    }

    /** The search box, empty. When the list has scrolled it away, that goes back to the top first. */
    private String find(String app, boolean open) throws Exception {
        if ((open || first("Search") == null && !top()) && !chats(app)) return "0\t0\tNot opened\tWhatsApp";
        String reply = press(first("Search"), "No search here");
        if (!reply.startsWith("T\t")) { refresh(); if (first("Search") != null) reply = press(first("Search"), ""); }
        if (reply.startsWith("T\t") && !reply.endsWith("\t")) { put(""); AccessibilityNodeInfo box = box(); if (box != null) reply = typing(box); }
        return reply;
    }

    private String one() throws Exception {
        AccessibilityNodeInfo box = box();
        if (box != null) return typing(box);
        Item message = chosen;
        chosen = null;
        refresh();
        if (atHome) return "H";
        AccessibilityNodeInfo root = ui.getRootInActiveWindow();
        String app = root == null ? "" : String.valueOf(root.getPackageName());
        if (shows("actions")) { // 1 a second time: write instead
            Root.sh("input keyevent 4");
            for (int i = 0; i < 10 && !isChat(); i++) { Thread.sleep(100); refresh(); }
        }
        if (isChat()) {
            if (message == null) return press(first("Text box"), "No message box here");
            synchronized (this) { int at = find(items, message); message = at < 0 ? null : items.get(at); }
            return message == null ? "0\t0\t\tThat message is not on the screen any more" : hold(message);
        }
        if (shows("files")) return card();
        if (shows("sessions")) return press(first("Find"), "");
        Item field = first("Text box");
        return field == null && WhatsApp.is(app) ? find(app, false) : press(field, "No text box here");
    }

    /** Presses a message long, which brings up what can be done with it. */
    private String hold(Item it) throws Exception {
        long before = SystemClock.uptimeMillis();
        if (!it.node.performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK)) {
            String at = it.box.centerX() + " " + it.box.centerY();
            Root.sh("input mouse swipe " + at + " " + at + " 800");
        }
        while (lastEvent < before && SystemClock.uptimeMillis() - before < 400) Thread.sleep(10);
        for (int i = 0; i < 15; i++) {
            settle(80, 400);
            refresh();
            if (shows("actions")) return move(0);
            Thread.sleep(80);
        }
        return "0\t0\tNo actions\t" + it.label;
    }

    // ---- the Claude app, for 663

    private void again() { synchronized (this) { current = null; index = -1; } refresh(); }

    /** Its list of sessions, from wherever the app was left. */
    private boolean sessions() throws Exception {
        Root.sh(Root.launchCommand(Claude.APP, ".mainactivity.MainActivity", false));
        int none = 0;
        for (int i = 0; i < 24; i++) {
            Thread.sleep(200);
            settle(150, 700);
            AccessibilityNodeInfo root = front();
            if (root != null && Claude.isPicker(String.valueOf(root.getPackageName()))) { Root.sh("input keyevent 4"); continue; } // left open by the last attaching
            if (root == null || !Claude.is(String.valueOf(root.getPackageName()))) continue;
            List<Claude.Bit> all = Claude.bits(root);
            if (Claude.isList(all)) { again(); return shows("sessions"); }
            Claude.Bit to = Claude.named(all, "code"), back = Claude.named(all, "go back|close.*|back");
            if (to != null) Claude.press(all, to).performAction(AccessibilityNodeInfo.ACTION_CLICK);
            else if (back != null) Claude.press(all, back).performAction(AccessibilityNodeInfo.ACTION_CLICK);
            else if (++none % 5 == 0) Root.sh("input keyevent 4"); // something in front, such as a sheet
        }
        return false;
    }

    /** The newest answer, read from its end upwards; the page is put back afterwards. */
    private String output() throws Exception {
        List<String[]> talk = new ArrayList<>();
        String text = null;
        int up = 0;
        for (int i = 0; i < 25 && scroll(true); i++) { Thread.sleep(80); settle(60, 300); }
        for (int wait = 0; wait < 12 && text == null; ) {
            AccessibilityNodeInfo root = front();
            if (root == null || !Claude.is(String.valueOf(root.getPackageName()))) break;
            List<String[]> now = Claude.talk(Claude.bits(root));
            if (now.isEmpty() && talk.isEmpty()) { wait++; Thread.sleep(250); continue; } // still loading
            talk = Claude.join(now, talk);
            text = Claude.latest(talk, false);
            if (text != null) break;
            if (up == 20 || !scroll(false)) { text = Claude.latest(talk, true); break; }
            up++;
            Thread.sleep(80);
            settle(80, 500);
        }
        for (int i = 0; i < up + 3 && up > 0 && scroll(true); i++) Thread.sleep(60);
        refresh();
        if (text == null || text.trim().isEmpty()) return "0\t0\tNothing yet\tNo output from Claude here";
        return "P\t" + Base64.getEncoder().encodeToString(text.getBytes("UTF-8"));
    }

    /** Opens the file picker, which starts at the recent files. */
    private String attach(Item add) throws Exception {
        if (!add.node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) tap(add);
        for (int i = 0; i < 12; i++) {
            Thread.sleep(200);
            settle(100, 500);
            again();
            if (shows("files")) return move(0);
            List<Item> all;
            synchronized (this) { all = new ArrayList<>(items); }
            Item files = pick2(all, "(add |attach |upload |browse |choose )?files?", "(add|attach|upload|browse|choose) .*files?.*");
            if (files == null || shows("session")) continue;
            if (!files.node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) tap(files);
            for (int j = 0; j < 25 && !shows("files"); j++) { Thread.sleep(150); again(); }
            break;
        }
        if (shows("files")) for (int j = 0; j < 10 && first("File") == null; j++) { Thread.sleep(150); again(); }
        return move(0); // or whatever is there, to pick from by hand
    }

    /** In the file picker: over to /sdcard, the phone's own storage, or to a real card if one is in. */
    private String card() throws Exception {
        AccessibilityNodeInfo root = front(), menu = root == null ? null : Claude.places(root);
        if (menu == null) return "0\t0\t\tNo list of places here";
        // The picker shows the phone's own storage under the phone's name.
        String name = Claude.storage(Root.sh("content query --uri content://com.android.externalstorage.documents/root --projection root_id:title"));
        if (!menu.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return "0\t0\t\tThe list of places did not open";
        for (int i = 0; i < 12; i++) {
            Thread.sleep(150);
            root = front();
            if (root == null) continue;
            List<Claude.Bit> all = Claude.bits(root);
            for (Claude.Bit b : all) {
                if (!b.text.equals(name) || b.heading) continue;
                AccessibilityNodeInfo row = b.node;
                while (row != null && !row.isClickable()) row = row.getParent();
                if (row != null && row.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return opened();
                Item it = new Item();
                it.box.set(b.box);
                tap(it);
                return opened();
            }
        }
        Root.sh("input keyevent 4");
        return "0\t0\tNo storage\tNot in the phone's list of places";
    }
    private String opened() throws Exception {
        Thread.sleep(300);
        settle(150, 1200);
        again();
        for (int i = 0; i < 10 && first("File") == null; i++) { Thread.sleep(150); again(); }
        return move(0);
    }

    /** A folder opens. A file goes back to Claude with it, ready to write. */
    private String choose(Item it) throws Exception {
        if (!it.node.refresh() || !it.node.isVisibleToUser() || !boxOf(it.node).equals(it.box)) {
            refresh();
            synchronized (this) { int at = find(items, it); if (at < 0) return "0\t0\t\tNot on the screen any more: " + it.label; it = items.get(at); }
        }
        if (!it.node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) tap(it); // a mouse click would only mark it
        Thread.sleep(300);
        settle(150, 1200);
        for (int i = 0; i < 20; i++) {
            again();
            if (shows("session")) {
                Item write = first("Text box");
                if (write != null) synchronized (this) { select(items.indexOf(write)); return "0\t0\tAttached, 1 to write\t" + it.label; }
            }
            if (shows("files") && first("File") != null) return move(0);
            Thread.sleep(150);
        }
        return move(0);
    }

    // ---- recording

    private Item pressed; // the latest button pressed, which may be the one that started a recording
    private java.lang.reflect.Method recorderUid;

    private AccessibilityNodeInfo front() { ui.clearCache(); return ui.getRootInActiveWindow(); }

    /** Whether the app in front is recording. Only root sees who records. */
    private boolean recording() throws Exception {
        AccessibilityNodeInfo root = ui.getRootInActiveWindow();
        android.content.Context c = ReplayPower.context();
        if (root == null || root.getPackageName() == null) return false;
        int uid = c.getPackageManager().getPackageUid(root.getPackageName().toString(), 0);
        if (recorderUid == null) recorderUid = android.media.AudioRecordingConfiguration.class.getMethod("getClientUid");
        for (android.media.AudioRecordingConfiguration r : c.getSystemService(android.media.AudioManager.class).getActiveRecordingConfigurations())
            if ((int) recorderUid.invoke(r) == uid) return true;
        return false;
    }

    /** Shares a finished clip to the chat it was made for, and only confirms WhatsApp's question if it names that chat. */
    private String note(String clip, String chat) throws Exception {
        if (!clip.matches(AudioShare.NAME)) return "0\t0\tNot sent\tNo clip";
        List<String> ids = WhatsApp.addresses(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(WhatsApp.SHORTCUTS)), java.nio.charset.StandardCharsets.UTF_8), chat);
        if (ids.size() != 1) return "0\t0\tNot sent\t" + (ids.isEmpty() ? "Could not find the address of " : "More than one chat is called ") + chat;
        String out = Root.sh("am start -W -n dev.local.macros/.MilesShare --es clip " + clip + " --es jid " + ids.get(0));
        if (!out.contains("Status: ok")) return "0\t0\tNot sent\tCould not open WhatsApp";
        boolean asked = false;
        for (long until = SystemClock.uptimeMillis() + 9000; SystemClock.uptimeMillis() < until; Thread.sleep(150)) {
            AccessibilityNodeInfo root = front();
            if (root == null || !WhatsApp.is(String.valueOf(root.getPackageName()))) continue;
            if (asked) {
                if (!WhatsApp.title(root).equals(chat)) continue;
                Thread.sleep(1200); // it copies the clip
                refresh();
                return "0\t0\tSent\tVoice message to " + chat;
            }
            AccessibilityNodeInfo ok = WhatsApp.confirm(root, chat);
            if (ok != null) asked = ok.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        }
        return asked ? "0\t0\tMaybe sent\tLook in WhatsApp" : "0\t0\tNot sent\tWhatsApp did not ask to share with " + chat;
    }

    private List<Item> buttons() {
        List<Item> all = new ArrayList<>();
        AccessibilityNodeInfo root = front();
        if (root != null) read(root, all);
        all.removeIf(it -> it.kind.equals("Text box"));
        return all;
    }

    /** First match of the first pattern that matches anything. */
    static int pick(List<String> labels, String... patterns) {
        for (String p : patterns) for (int i = 0; i < labels.size(); i++)
            if (labels.get(i).toLowerCase(Locale.ROOT).matches(p)) return i;
        return -1;
    }
    private static Item pick2(List<Item> all, String... patterns) {
        List<String> labels = new ArrayList<>();
        for (Item it : all) labels.add(it.label);
        int i = pick(labels, patterns);
        return i < 0 ? null : all.get(i);
    }
    static final String[] PAUSE = {"pause( recording| voice message)?", "pause.*"},
            RESUME = {"(resume|continue)( recording| voice message)?", "(resume|continue).*", "record( voice message)?"},
            END = {"(stop|finish|end)( recording| memo)?", "(done|save)", "stop.*"};

    private void press(Item it) throws Exception {
        if (!it.node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) tap(it);
    }

    private String pause(boolean pause) throws Exception {
        Item it = pick2(buttons(), pause ? PAUSE : RESUME);
        if (it == null) return "0\t0\tNo " + (pause ? "pause" : "resume") + " button found\tTurn to pick one yourself, click presses it";
        press(it);
        return pause ? "0\t0\tPaused\tClick goes on · hold finishes" : "0\t0\tRecording\tClick pauses · hold finishes";
    }

    /** WhatsApp: send it. Anywhere else: press stop, done or save, or the button that began it. */
    private String end() throws Exception {
        AccessibilityNodeInfo root = front();
        boolean chat = root != null && WhatsApp.is(String.valueOf(root.getPackageName()));
        List<Item> all = buttons();
        Item it = null;
        if (chat) { for (Item b : all) if (isSend(b)) it = b; }
        else it = pick2(all, END);
        if (it == null && !chat && pressed != null && pressed.node != null && pressed.node.refresh()) it = pressed;
        if (it == null) return "0\t0\tStill recording\tNo stop button found. Turn to pick one, click presses it";
        press(it);
        for (int i = 0; i < 15 && recording(); i++) Thread.sleep(100);
        refresh();
        if (recording()) return "0\t0\tStill recording\tTurn to pick a button, click presses it";
        return chat ? "0\t0\tSent\tVoice message" : "0\t0\tRecording\tstopped";
    }

    // ---- typing

    private void hideKeyboard() throws Exception {
        if (!keyboardOpen()) return;
        Root.sh("input keyevent 4"); // with a keyboard open, Back only closes that
        for (int i = 0; i < 10 && keyboardOpen(); i++) Thread.sleep(60);
        settle(80, 600);
    }

    private synchronized boolean isChat() { return view.equals("chat"); }

    /** As a mouse: a finger on a phone in a pocket brings up Samsung's accidental touch screen, which then covers everything. */
    private static void tap(Item it) throws Exception { Root.sh("input mouse tap " + it.box.centerX() + " " + it.box.centerY()); }

    /** Some boxes only take the focus when really tapped. */
    private void focusBox() throws Exception {
        refresh();
        Item box = null;
        synchronized (this) { for (Item it : items) if (it.node != null && it.node.isEditable()) box = it; }
        if (box != null) tap(box);
    }

    private boolean keyboardOpen() {
        for (AccessibilityWindowInfo w : ui.getWindows()) if (w.getType() == AccessibilityWindowInfo.TYPE_INPUT_METHOD) return true;
        return false;
    }

    /** The text box being edited, if its keyboard is open. Password boxes are left to the phone. */
    private AccessibilityNodeInfo box() {
        if (!keyboardOpen()) return null;
        AccessibilityNodeInfo n = ui.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (n == null || !n.refresh() || !n.isEditable() || n.isPassword()) return null;
        return n;
    }

    private String typing(AccessibilityNodeInfo box) throws Exception {
        Item it = new Item();
        name(box, it);
        String hint = clean(box.getHintText());
        if (hint.isEmpty()) hint = box.isShowingHintText() ? clean(box.getText()) : clean(box.getContentDescription());
        if (hint.isEmpty()) hint = fromId(box.getViewIdResourceName());
        CharSequence text = box.isShowingHintText() ? "" : box.getText();
        // Some chat apps report their hint as ordinary text.
        if (text != null && clean(text).equals(hint)) text = "";
        String app = String.valueOf(box.getPackageName());
        if (WhatsApp.is(app)) {
            if (text != null && WhatsApp.isHint(clean(text))) text = "";
            hint = WhatsApp.boxName(box);
        }
        if (Claude.is(app)) hint = "To Claude";
        if (hint.length() > 40) hint = hint.substring(0, 40);
        return "T\t" + (hint.isEmpty() ? "Text box" : hint) + "\t"
                + Base64.getEncoder().encodeToString((text == null ? "" : text.toString()).getBytes("UTF-8"))
                + (numbers(box) ? "\tnumbers" : "");
    }

    /** A box for numbers or a phone number. Some apps tell only the keyboard, not the screen reader. */
    private static boolean numbers(AccessibilityNodeInfo box) {
        int type = box.getInputType();
        if (type == 0) try {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("inputType=0x([0-9a-f]+)").matcher(Root.sh("dumpsys input_method | grep -m1 inputType="));
            if (m.find()) type = (int) Long.parseLong(m.group(1), 16);
        } catch (Exception e) { return false; }
        type &= android.text.InputType.TYPE_MASK_CLASS;
        return type == android.text.InputType.TYPE_CLASS_NUMBER || type == android.text.InputType.TYPE_CLASS_PHONE;
    }

    private String put(String text) {
        AccessibilityNodeInfo n = box();
        if (n == null) return "0\t0\tKeyboard\tclosed";
        Bundle b = new Bundle();
        b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
        if (!n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b)) return "0\t0\tNot typed\tThis box does not accept typing from the watch";
        b = new Bundle();
        b.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, text.length());
        b.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, text.length());
        n.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, b);
        SystemClock.sleep(60);
        try { settle(60, 250); } catch (InterruptedException ignored) {}
        StringBuilder out = new StringBuilder("K");
        for (String s : suggestions()) out.append('\t').append(s);
        return out.toString();
    }

    /** Words in the keyboard's suggestion bar: the pressable texts above its first row of keys, middle one first. */
    private List<String> suggestions() {
        List<String> words = new ArrayList<>();
        List<Item> found = new ArrayList<>();
        for (AccessibilityWindowInfo w : ui.getWindows()) {
            if (w.getType() != AccessibilityWindowInfo.TYPE_INPUT_METHOD) continue;
            AccessibilityNodeInfo root = w.getRoot(PREFETCH);
            if (root != null) walk(root, found, new ArrayList<>(), 0);
        }
        int keys = Integer.MAX_VALUE, middle = 0;
        for (Item it : found) if (it.label.equalsIgnoreCase("q")) { keys = it.box.top; middle = it.box.width() * 5; }
        final int centre = middle;
        List<Item> bar = new ArrayList<>();
        for (Item it : found) if (it.box.bottom <= keys + 5 && it.label.matches("[A-Za-z']{1,20}")) bar.add(it);
        bar.sort((x, y) -> Math.abs(x.box.centerX() - centre) - Math.abs(y.box.centerX() - centre));
        for (Item it : bar) if (words.size() < 3) words.add(it.label);
        return words;
    }

    /** Presses the app's own Send button, or the keyboard's enter key when there is none. */
    private String send() throws Exception {
        AccessibilityNodeInfo n = box();
        if (n == null) return "0\t0\tKeyboard\tclosed";
        settle(80, 500);
        if (WhatsApp.is(String.valueOf(n.getPackageName())) && !WhatsApp.isEntry(n)) { // a search: on to what it found
            hideKeyboard();
            synchronized (this) { current = null; index = -1; }
            refresh();
            return "E";
        }
        Item best = sendButton(n);
        if (best != null && best.node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return "0\t0\tSent\tHold again to exit";
        if (!Claude.is(String.valueOf(n.getPackageName())) // there it is only a new line
                && n.getActionList().contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER)
                && n.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.getId()))
            return "0\t0\tEntered\tHold again to exit";
        return "0\t0\tNo send button\tYour text is in the box. Hold again to exit";
    }

    private Item sendButton(AccessibilityNodeInfo n) {
        // Read everything: a tidied list may leave the Send button out.
        List<Item> all = new ArrayList<>();
        ui.clearCache();
        AccessibilityNodeInfo root = ui.getRootInActiveWindow();
        if (root != null) read(root, all);
        Rect at = boxOf(n);
        Item best = null;
        long nearest = Long.MAX_VALUE;
        for (Item it : all) {
            if (it.kind.equals("Text box") || !isSend(it) && !(Claude.is(String.valueOf(n.getPackageName())) && it.label.matches("(?i)(send|queue|submit)( .*)?"))) continue;
            long d = Math.abs(it.box.centerY() - at.centerY()) + Math.abs(it.box.centerX() - at.centerX()) / 4;
            if (d < nearest) { nearest = d; best = it; }
        }
        return best;
    }

    static boolean isSend(String label, String id) {
        return label.toLowerCase(Locale.ROOT).matches("send( message| reply| comment)?|reply|post")
                || (id != null && id.substring(id.indexOf('/') + 1).toLowerCase(Locale.ROOT).matches("(.*_)?send(_?(btn|button|icon|message))?"));
    }
    private static boolean isSend(Item it) { return isSend(it.label, it.node.getViewIdResourceName()); }

    static Rect boxOf(AccessibilityNodeInfo n) { Rect r = new Rect(); n.getBoundsInScreen(r); return r; }

    // ---- reading the screen

    static final int PREFETCH = AccessibilityNodeInfo.FLAG_PREFETCH_DESCENDANTS_HYBRID;

    static final class Shape { int head, tail = 2, start; String view = ""; }

    /** Fills the list with the active window, any open keyboard, then Back and Home. Returns the window id. */
    private int scan(List<Item> out, Shape shape) {
        ui.clearCache();
        int id = -1;
        AccessibilityNodeInfo root = null;
        for (int i = 0; root == null && i < 5; i++) {
            if (i > 0) SystemClock.sleep(100);
            root = ui.getRootInActiveWindow();
            if (root == null) for (AccessibilityWindowInfo w : ui.getWindows()) {
                if (w.getType() == AccessibilityWindowInfo.TYPE_APPLICATION) root = w.getRoot(PREFETCH);
                if (root != null) break;
            }
        }
        atHome = root != null && home.contentEquals(root.getPackageName() == null ? "" : root.getPackageName());
        if (root != null) {
            id = root.getWindowId();
            if (WhatsApp.is(String.valueOf(root.getPackageName()))) {
                // The emoji that come up with a pressed message are a window of their own, in front of the buttons.
                if (!WhatsApp.menu(root)) for (AccessibilityWindowInfo w : ui.getWindows()) {
                    AccessibilityNodeInfo behind = w.getType() == AccessibilityWindowInfo.TYPE_APPLICATION ? w.getRoot(PREFETCH) : null;
                    if (behind != null && WhatsApp.is(String.valueOf(behind.getPackageName())) && WhatsApp.actions(behind, out, shape)) return id;
                }
                if (WhatsApp.read(root, out, shape)) return id;
            }
            if (Claude.is(String.valueOf(root.getPackageName())) && Claude.read(root, out, shape)) return id;
            if (Claude.isPicker(String.valueOf(root.getPackageName())) && Claude.pick(root, out, shape)) return id;
            read(root, out);
        }
        for (AccessibilityWindowInfo w : ui.getWindows()) {
            if (w.getType() != AccessibilityWindowInfo.TYPE_INPUT_METHOD || w.getId() == id) continue;
            AccessibilityNodeInfo keys = w.getRoot(PREFETCH);
            int from = out.size();
            if (keys != null) read(keys, out);
            for (int i = from; i < out.size(); i++) out.get(i).kind = "Keyboard";
        }
        for (int key : new int[]{4, 3}) {
            Item it = new Item();
            it.key = key; it.label = key == 4 ? "Back" : "Home"; it.kind = "Phone button"; it.source = "own";
            out.add(it);
        }
        return id;
    }

    private void read(AccessibilityNodeInfo root, List<Item> out) {
        List<Item> found = new ArrayList<>();
        List<Words> words = new ArrayList<>();
        walk(root, found, words, 0);
        Rect screen = boxOf(root);
        for (Item it : found) if (it.label.isEmpty()) guess(it, words, screen);
        number(found, words);
        for (Item it : found) {
            // A wrapper and its content can both be pressable: keep one of an identical pair.
            Item last = out.isEmpty() ? null : out.get(out.size() - 1);
            if (last != null && last.box.equals(it.box) && last.label.equals(it.label)) {
                if (last.state.isEmpty()) out.set(out.size() - 1, it);
                continue;
            }
            out.add(it);
        }
    }

    private static boolean actionable(AccessibilityNodeInfo n) {
        return n.isClickable() || n.isCheckable() || n.isEditable()
                || n.getActionList().contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK);
    }

    /** Returns whether anything pressable was found at or under n. */
    private boolean walk(AccessibilityNodeInfo n, List<Item> found, List<Words> words, int depth) {
        if (depth > 70 || found.size() >= MAX || !n.isVisibleToUser()) return false;
        boolean press = n.isEnabled() && actionable(n);
        Item it = null;
        int at = found.size();
        if (press) {
            it = new Item();
            it.node = n;
            n.getBoundsInScreen(it.box);
            name(n, it);
            if (it.box.isEmpty()) it = null; else found.add(it);
        }
        if (!press) {
            String own = own(n);
            if (!own.isEmpty()) words.add(new Words(own, boxOf(n)));
        }
        boolean inside = false;
        for (int i = 0, count = n.getChildCount(); i < count; i++) {
            AccessibilityNodeInfo child = n.getChild(i, PREFETCH);
            if (child != null) inside |= walk(child, found, words, depth + 1);
        }
        // An unnamed box around other buttons is layout, not something to pick.
        if (it != null && inside && it.label.isEmpty()) { found.remove(at); it = null; }
        return it != null || inside;
    }

    static String clean(CharSequence s) {
        if (s == null) return "";
        String t = s.toString().replaceAll("[\\s\\u200b-\\u200f\\u202a-\\u202e\\u2066-\\u2069\\ufffc]+", " ").trim();
        // Private-use characters are icon fonts and show as empty boxes.
        return t.replaceAll("\\p{Co}", "").trim();
    }

    static String own(AccessibilityNodeInfo n) {
        String s = clean(n.getContentDescription());
        return s.isEmpty() && !n.isPassword() ? clean(n.getText()) : s;
    }

    private void name(AccessibilityNodeInfo n, Item it) {
        String type = String.valueOf(n.getClassName());
        type = type.substring(type.lastIndexOf('.') + 1);
        boolean edit = n.isEditable();
        it.kind = edit ? "Text box" : type.contains("Switch") || type.contains("Toggle") ? "Switch" : type.contains("CheckBox") ? "Checkbox"
                : type.contains("Radio") ? "Option" : type.contains("SeekBar") ? "Slider" : type.contains("Spinner") ? "Menu"
                : type.contains("Tab") ? "Tab" : type.contains("Image") ? "Icon" : "Button";
        it.source = "own";
        if (edit) { // the field's name first, then what is typed in it
            String hint = clean(n.getHintText()), typed = n.isPassword() || n.isShowingHintText() ? "" : clean(n.getText());
            if (hint.isEmpty()) hint = clean(n.getContentDescription());
            if (hint.isEmpty() && n.isShowingHintText()) hint = clean(n.getText());
            if (hint.isEmpty() && n.isPassword()) hint = "Password";
            it.label = hint.isEmpty() ? typed : typed.isEmpty() || typed.equals(hint) ? hint : hint + ": " + typed;
        } else it.label = own(n);
        if (it.label.isEmpty()) {
            StringBuilder b = new StringBuilder();
            below(n, b, 0);
            it.label = b.toString();
            it.source = "inside";
        }
        if (it.label.isEmpty() && n.getLabeledBy() != null) { it.label = own(n.getLabeledBy()); it.source = "labelled"; }
        if (it.label.isEmpty()) { it.label = clean(n.getTooltipText()); it.source = "tooltip"; }
        if (it.label.isEmpty()) { it.label = clean(n.getHintText()); it.source = "hint"; }
        if (it.label.length() > LONGEST) it.label = it.label.substring(0, LONGEST) + "…";
        String said = clean(n.getStateDescription()); // what the app itself says, such as "50%" or "Correct"
        if (!said.isEmpty() && !said.equalsIgnoreCase(it.label)) it.state = said.length() > 40 ? said.substring(0, 40) : said;
        else if (n.isCheckable()) it.state = n.isChecked() ? "on" : "off";
        else if (n.isSelected()) it.state = "selected";
    }

    /** What the parts of a button say, leaving out other buttons inside it. */
    private void below(AccessibilityNodeInfo n, StringBuilder out, int depth) {
        for (int i = 0, count = n.getChildCount(); i < count && depth < 12 && out.length() < LONGEST; i++) {
            AccessibilityNodeInfo child = n.getChild(i, PREFETCH);
            if (child == null || !child.isVisibleToUser() || actionable(child)) continue;
            String s = own(child);
            if (s.isEmpty()) below(child, out, depth + 1);
            else if (out.indexOf(s) < 0) out.append(out.length() == 0 ? "" : ", ").append(s);
        }
    }

    // ---- buttons the app gave no name

    private static final Set<String> PLAIN = new HashSet<>(java.util.Arrays.asList(("view layout container content button btn image img "
            + "imageview imagebutton icon ic iv ib ll rl fl cl tv root wrapper frame item row cell card group holder parent main id "
            + "clickable touch area click action resource name obfuscated linear relative constraint compose").split(" ")));

    /** "btnSendMessage" becomes "send message"; ids that say nothing give "". */
    static String fromId(String id) {
        if (id == null) return "";
        StringBuilder out = new StringBuilder();
        for (String w : id.substring(id.indexOf('/') + 1).replaceAll("([a-z0-9])([A-Z])", "$1 $2").toLowerCase(java.util.Locale.ROOT).split("[^a-z]+"))
            if (w.length() > 2 && !PLAIN.contains(w) && w.matches(".*[aeiouy].*")) out.append(out.length() == 0 ? "" : " ").append(w);
        return out.toString();
    }

    private static boolean around(Words w, Item it) {
        return w.box.contains(it.box) && w.box.height() > it.box.height() * 2;
    }

    /** Buttons that still share a guessed name are counted: "Switch 3 of 7, Physics". */
    private static void number(List<Item> found, List<Words> words) {
        java.util.Map<String, List<Item>> same = new java.util.LinkedHashMap<>();
        for (Item it : found) {
            if (!it.source.equals("near") && !it.source.equals("id") && !it.source.equals("place")) continue;
            Words section = null;
            for (Words w : words) if (around(w, it) && (section == null || section.box.contains(w.box))) section = w;
            String group = section == null ? "" : section.text;
            same.computeIfAbsent(it.label + "\n" + (it.under ? "^" : "") + group, k -> new ArrayList<>()).add(it);
        }
        for (java.util.Map.Entry<String, List<Item>> e : same.entrySet()) {
            List<Item> all = e.getValue();
            String group = e.getKey().substring(e.getKey().indexOf('\n') + 1);
            if (group.startsWith("^")) group = group.substring(1);
            for (int i = 0; i < all.size(); i++) {
                Item it = all.get(i);
                String count = all.size() == 1 ? "" : " " + (i + 1) + " of " + all.size();
                if (it.under) { it.label = (count.isEmpty() ? "" : it.kind + count) + " under " + it.label; it.label = it.label.trim(); continue; }
                if (it.source.equals("place")) it.label = group.isEmpty() ? it.label + count : it.kind + count + ", " + group;
                else if (!count.isEmpty()) it.label += count + (group.isEmpty() ? "" : ", " + group);
            }
        }
    }

    /** The text of the row a button sits in, title first; else the closest text above or below. */
    private static String beside(Item it, List<Words> words) {
        Words best = null;
        long nearest = Long.MAX_VALUE;
        for (Words w : words) {
            if (around(w, it)) continue; // the heading of a whole section, not of this row
            boolean row = w.box.bottom > it.box.top && w.box.top < it.box.bottom;
            long dx = Math.max(0, Math.max(w.box.left - it.box.right, it.box.left - w.box.right));
            long dy = row ? 0 : Math.max(w.box.top - it.box.bottom, it.box.top - w.box.bottom);
            if (!row && dx + dy > 260) continue;
            long d = row ? dx : 10000 + dx + dy;
            if (d < nearest) { nearest = d; best = w; }
        }
        if (best == null) return "";
        if (nearest >= 10000) { it.under = true; return best.text; }
        List<Words> column = new ArrayList<>();
        for (Words w : words)
            if (!around(w, it) && w.box.bottom > it.box.top && w.box.top < it.box.bottom && Math.abs(w.box.left - best.box.left) < 40) column.add(w);
        column.sort((x, y) -> x.box.top - y.box.top);
        StringBuilder out = new StringBuilder();
        for (Words w : column) if (out.length() < 200) out.append(out.length() == 0 ? "" : ", ").append(w.text);
        return out.toString();
    }

    private void guess(Item it, List<Words> words, Rect screen) {
        String id = fromId(it.node.getViewIdResourceName());
        if (!id.isEmpty()) {
            it.label = Character.toUpperCase(id.charAt(0)) + id.substring(1);
            it.source = "id";
            return;
        }
        String row = beside(it, words);
        if (!row.isEmpty()) {
            it.label = it.kind.equals("Icon") || it.kind.equals("Button") ? it.kind + " by " + row : row;
            it.source = "near";
            return;
        }
        int x = (it.box.centerX() - screen.left) * 3 / Math.max(1, screen.width()), y = (it.box.centerY() - screen.top) * 3 / Math.max(1, screen.height());
        it.label = it.kind + ", " + new String[]{"top", "middle", "bottom"}[Math.max(0, Math.min(2, y))] + " "
                + new String[]{"left", "centre", "right"}[Math.max(0, Math.min(2, x))];
        it.source = "place";
    }

    /** Scrolls the largest scrollable area that runs up and down. */
    private boolean scroll(boolean forward) {
        AccessibilityNodeInfo root = ui.getRootInActiveWindow();
        if (root == null) return false;
        AccessibilityNodeInfo[] best = {null};
        largest(root, best, new long[]{0}, forward, 0);
        return best[0] != null && best[0].performAction(forward
                ? AccessibilityNodeInfo.ACTION_SCROLL_FORWARD : AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
    }

    private void largest(AccessibilityNodeInfo n, AccessibilityNodeInfo[] best, long[] area, boolean forward, int depth) {
        if (depth > 70 || !n.isVisibleToUser()) return;
        if (n.isScrollable()) {
            List<AccessibilityNodeInfo.AccessibilityAction> can = n.getActionList();
            boolean way = can.contains(forward ? AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD
                    : AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
            // Pages that slide sideways would change tab instead of scrolling.
            String type = String.valueOf(n.getClassName());
            boolean sideways = type.contains("ViewPager") || type.contains("Horizontal")
                    || ((can.contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_LEFT)
                        || can.contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_RIGHT))
                        && !can.contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_UP)
                        && !can.contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_DOWN));
            Rect r = boxOf(n);
            long size = (long) r.width() * r.height();
            if (way && !sideways && size > area[0]) { area[0] = size; best[0] = n; }
        }
        for (int i = 0, count = n.getChildCount(); i < count; i++) {
            AccessibilityNodeInfo child = n.getChild(i, PREFETCH);
            if (child != null) largest(child, best, area, forward, depth + 1);
        }
    }
}
