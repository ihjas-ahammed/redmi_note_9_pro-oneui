package dev.local.macros;

import android.graphics.Rect;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Scroll mode in the Claude app: the sessions of its Code page, then for the one you open its latest output, whether it
 * runs, the message box and attaching. The app has no element ids, so this goes by its descriptions. Android's file
 * picker is here too, since that is what attaching opens.
 */
final class Claude {
    static final String APP = "com.anthropic.claude";
    static final String OUTPUT = "Latest output", WRITE = "Write a message", ATTACH = "Attach files", CARD = "Go to sdcard";

    static boolean is(String pkg) { return pkg.equals(APP); }
    static boolean isPicker(String pkg) { return pkg.endsWith(".documentsui"); }

    /** One element that says or does something, in reading order. */
    static final class Bit {
        AccessibilityNodeInfo node;
        String text = "", about = "", state = "";
        boolean press, heading, edit;
        int inside = -1; // the nearest pressable element around it, or -1
        final Rect box = new Rect();
    }

    private static void walk(AccessibilityNodeInfo n, List<Bit> out, int around, int depth) {
        if (depth > 70 || out.size() > 900 || !n.isVisibleToUser()) return;
        Bit b = new Bit();
        b.node = n;
        b.text = n.isEditable() ? "" : clean(n.getText());
        b.about = ScreenCursor.clean(n.getContentDescription());
        b.state = ScreenCursor.clean(n.getStateDescription());
        b.press = n.isClickable();
        b.heading = n.isHeading();
        b.edit = n.isEditable();
        b.inside = around;
        n.getBoundsInScreen(b.box);
        if (b.press || b.edit || !b.text.isEmpty() || !b.about.isEmpty()) out.add(b);
        if (b.press) around = out.size() - 1;
        for (int i = 0, count = n.getChildCount(); i < count; i++) {
            AccessibilityNodeInfo c = n.getChild(i, ScreenCursor.PREFETCH);
            if (c != null) walk(c, out, around, depth + 1);
        }
    }
    private static String clean(CharSequence s) { return s == null ? "" : s.toString().replace('\uFFFC', ' ').trim(); }

    static List<Bit> bits(AccessibilityNodeInfo root) {
        List<Bit> all = new ArrayList<>();
        walk(root, all, -1, 0);
        return all;
    }
    static Bit named(List<Bit> all, String pattern) {
        for (Bit b : all) if (b.about.toLowerCase(Locale.ROOT).matches(pattern) && b.node.isEnabled()) return b;
        return null;
    }
    /** What to press for it: itself, or the button it is drawn in. */
    static AccessibilityNodeInfo press(List<Bit> all, Bit b) { return b.press || b.inside < 0 ? b.node : all.get(b.inside).node; }

    static boolean isList(List<Bit> all) { return named(all, "search sessions") != null; }
    static boolean isSession(List<Bit> all) {
        if (named(all, "go back") == null || named(all, "add files.*") == null || isList(all)) return false;
        for (Bit b : all) if (b.heading && b.text.equals("New session")) return false;
        return true;
    }

    /** False when this is some other page, which then shows as any app does. */
    static boolean read(AccessibilityNodeInfo root, List<ScreenCursor.Item> out, ScreenCursor.Shape shape) {
        List<Bit> all = bits(root);
        if (isList(all)) list(all, out, shape);
        else if (isSession(all)) session(all, out, shape);
        else return false;
        return true;
    }

    private static ScreenCursor.Item item(AccessibilityNodeInfo n, String label, String kind) {
        ScreenCursor.Item it = new ScreenCursor.Item();
        it.node = n;
        it.label = label;
        it.kind = kind;
        it.source = "app";
        n.getBoundsInScreen(it.box);
        return it;
    }
    private static void back(List<ScreenCursor.Item> out, String label) {
        ScreenCursor.Item it = new ScreenCursor.Item();
        it.key = 4;
        it.label = label;
        it.kind = "Phone button";
        it.source = "own";
        out.add(it);
    }

    private static void list(List<Bit> all, List<ScreenCursor.Item> out, ScreenCursor.Shape shape) {
        shape.view = "sessions";
        for (Bit b : all) {
            String state = state(b.text, b.about);
            if (state == null || b.inside < 0) continue;
            ScreenCursor.Item it = item(all.get(b.inside).node, b.text, "Session");
            it.state = state;
            out.add(it);
        }
        Bit search = named(all, "search sessions");
        out.add(item(search.node, "Search sessions", "Find"));
        shape.tail = 1;
    }

    /** "Fix the clock, Pinned, Working, 2 minutes ago" is "Working, 2 minutes ago" for the session "Fix the clock"; null when it is no session. */
    static String state(String title, String about) {
        if (title.isEmpty() || !about.startsWith(title + ", ")) return null;
        String s = about.substring(title.length() + 2);
        if (s.startsWith("Pinned, ")) s = s.substring(8);
        return s.replaceAll(" minutes? ago", " min ago").replaceAll(" hours? ago", " h ago");
    }

    private static void session(List<Bit> all, List<ScreenCursor.Item> out, ScreenCursor.Shape shape) {
        shape.view = "session";
        Bit box = null, add = named(all, "add files.*");
        for (Bit b : all) if (b.edit) box = b;
        out.add(item(add.node, OUTPUT, "Read"));
        out.add(item(add.node, status(all), "Status"));
        if (box != null) out.add(item(box.node, WRITE, "Text box"));
        out.add(item(press(all, add), ATTACH, "Attach"));
        back(out, "Back to sessions");
        shape.tail = 1;
    }

    /** Whether it runs, and what the app says about it. */
    static String status(List<Bit> all) {
        boolean runs = named(all, "stop responding") != null;
        StringBuilder b = new StringBuilder(runs ? "Running" : "Not running");
        for (Bit x : all) {
            String s = x.text.isEmpty() ? x.about : x.text;
            if (s.matches("(?i)[0-9]+ (running tasks?|waiting)|claude is (?!ai).{3,40}|.{0,20}needs (your )?(input|approval|permission).{0,20}") && b.indexOf(s) < 0 && s.length() < 60)
                b.append(" · ").append(s);
        }
        return b.toString();
    }

    // ---- the latest output

    /** What stands in the conversation on this page, in order: P words of Claude, U a message of yours, T something it did. */
    static List<String[]> talk(List<Bit> all) {
        List<String[]> out = new ArrayList<>();
        int end = Integer.MAX_VALUE, last = 0;
        for (Bit b : all) if (b.edit) end = b.box.top;
        for (Bit b : all) {
            if (b.text.isEmpty() || b.box.top >= end || header(all, b)) continue;
            if (b.box.bottom <= last) continue; // higher up again: something that floats over the conversation
            last = b.box.top;
            Bit in = b.inside < 0 ? null : all.get(b.inside);
            // Yours stand in a bubble that leaves the left side free. What it did can be opened over the full width.
            String kind = in == null ? "P" : in.node.isLongClickable() && in.box.left > 100 ? "U" : "T";
            out.add(new String[]{kind, b.text});
        }
        return out;
    }
    private static boolean header(List<Bit> all, Bit b) { // the title floats over the conversation
        for (int i = b.inside; i >= 0; i = all.get(i).inside) if (all.get(i).heading) return true;
        return b.heading && b.box.bottom <= 270;
    }

    /** Puts the page above in front of what was read before; both show some of the same. */
    static List<String[]> join(List<String[]> above, List<String[]> below) {
        if (below.isEmpty()) return above;
        for (int i = 0; i < above.size(); i++) {
            int n = 0;
            while (i + n < above.size() && n < below.size() && above.get(i + n)[1].equals(below.get(n)[1])) n++;
            if (n > 0 && (i + n == above.size() || n == below.size())) {
                List<String[]> out = new ArrayList<>(above.subList(0, i));
                out.addAll(below);
                return out;
            }
        }
        List<String[]> out = new ArrayList<>(above);
        out.addAll(below);
        return out;
    }

    /** The newest words of Claude without a break. null while its beginning is not on what was read. */
    static String latest(List<String[]> talk, boolean all) {
        int end = talk.size() - 1;
        while (end >= 0 && !talk.get(end)[0].equals("P")) end--;
        if (end < 0) return all ? "" : null;
        int start = end;
        while (start > 0 && talk.get(start - 1)[0].equals("P")) start--;
        if (start == 0 && !all) return null;
        StringBuilder b = new StringBuilder();
        for (int i = start; i <= end; i++) b.append(b.length() == 0 ? "" : " ").append(talk.get(i)[1]);
        return b.toString();
    }

    // ---- Android's file picker

    /** The title of a real SD card in the list of Android's storage, else of the phone's own. */
    static String storage(String rows) {
        String own = "";
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?m)^Row: \\d+ root_id=(.*?), title=(.*)$").matcher(rows);
        while (m.find()) {
            if (m.group(1).matches("[0-9A-F]{4}-[0-9A-F]{4}")) return m.group(2).trim();
            if (m.group(1).equals("primary")) own = m.group(2).trim();
        }
        return own;
    }

    private static String id(AccessibilityNodeInfo n) {
        String s = n.getViewIdResourceName();
        return s == null ? "" : s.substring(s.indexOf('/') + 1);
    }
    private static String title(AccessibilityNodeInfo n, int depth) {
        if (id(n).equals("title") && n.getText() != null) return ScreenCursor.clean(n.getText());
        for (int i = 0; i < n.getChildCount() && depth < 12; i++) {
            AccessibilityNodeInfo c = n.getChild(i, ScreenCursor.PREFETCH);
            String s = c == null ? "" : title(c, depth + 1);
            if (!s.isEmpty()) return s;
        }
        return "";
    }
    private static void files(AccessibilityNodeInfo n, List<ScreenCursor.Item> out, int depth) {
        if (depth > 50 || !n.isVisibleToUser()) return;
        if (id(n).equals("item_root")) {
            String name = title(n, 0);
            if (!name.isEmpty()) out.add(item(n, name, "File"));
            return;
        }
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo c = n.getChild(i, ScreenCursor.PREFETCH);
            if (c != null) files(c, out, depth + 1);
        }
    }

    /** Files and folders only, then the way to /sdcard. False when there are none, such as with its side menu open. */
    static boolean pick(AccessibilityNodeInfo root, List<ScreenCursor.Item> out, ScreenCursor.Shape shape) {
        AccessibilityNodeInfo menu = places(root);
        if (menu == null) return false;
        files(root, out, 0);
        out.add(item(menu, CARD, "Place"));
        back(out, "Back");
        shape.view = "files";
        shape.tail = 2;
        return true;
    }
    /** The button that opens the side menu with the places to look in. */
    static AccessibilityNodeInfo places(AccessibilityNodeInfo root) {
        Bit b = named(bits(root), "show roots|open navigation.*");
        return b == null ? null : b.node;
    }
}
