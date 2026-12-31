package dev.local.macros;

import android.graphics.Rect;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Scroll mode in WhatsApp: only search and chat names in the list, only messages and the message box in a chat. */
final class WhatsApp {
    private static final int MAX = ScreenCursor.LONGEST;

    static boolean is(String pkg) { return pkg.equals("com.whatsapp") || pkg.equals("com.whatsapp.w4b"); }
    static boolean isHint(String text) { return text.matches("(?i)message|search.*|ask meta ai.*|type a message"); }
    static boolean isEntry(AccessibilityNodeInfo n) { return "entry".equals(id(n)); }
    static String boxName(AccessibilityNodeInfo n) { return isEntry(n) ? "Message" : "Search chats"; }

    private static String id(AccessibilityNodeInfo n) {
        String s = n.getViewIdResourceName();
        return s == null ? "" : s.substring(s.indexOf('/') + 1);
    }

    private static final class Found {
        AccessibilityNodeInfo entry, search, field, list, voice, send;
        boolean picker;
        final List<AccessibilityNodeInfo> names = new ArrayList<>();
        long listArea;
    }

    /** False when this is some other WhatsApp page, which then shows as any app does. */
    static boolean read(AccessibilityNodeInfo root, List<ScreenCursor.Item> out, ScreenCursor.Shape shape) {
        Found f = new Found();
        look(root, f, 0);
        boolean ours = f.entry != null || !f.names.isEmpty() || f.field != null;
        if (f.entry != null) chat(root, f, out, shape);
        else if (ours) list(f, out, shape);
        note(root, ours ? shape.view : "other", out);
        return ours;
    }

    private static final java.util.Set<String> noted = new java.util.HashSet<>();

    /** For fixing this after a WhatsApp update: element names, types and sizes of each kind of page, once, never any text. */
    private static void note(AccessibilityNodeInfo root, String view, List<ScreenCursor.Item> out) {
        if (!noted.add(view)) return;
        StringBuilder b = new StringBuilder("## " + view + ":");
        for (ScreenCursor.Item it : out) b.append(' ').append(it.kind.replace(' ', '-')).append(it.label.length());
        outline(root, b.append('\n'), 0, new int[1]);
        // One small file per kind of page, kept until a later look replaces it.
        try (java.io.FileWriter w = new java.io.FileWriter("/data/local/tmp/tapmacros-whatsapp-" + view + ".txt")) { w.write(b.toString()); }
        catch (java.io.IOException e) { System.err.println("note: " + e); }
    }

    private static void outline(AccessibilityNodeInfo n, StringBuilder b, int depth, int[] count) {
        if (depth > 50 || count[0]++ > 400) return;
        String type = String.valueOf(n.getClassName());
        Rect r = ScreenCursor.boxOf(n);
        b.append(" ".repeat(Math.min(depth, 40))).append(type.substring(type.lastIndexOf('.') + 1)).append(" #").append(id(n))
                .append(n.isClickable() ? " C" : "").append(n.isLongClickable() ? " L" : "").append(n.isEditable() ? " E" : "")
                .append(n.isScrollable() ? " S" : "").append(n.isVisibleToUser() ? "" : " hidden")
                .append(n.getText() == null ? "" : " t" + n.getText().length())
                .append(n.getContentDescription() == null ? "" : " d" + n.getContentDescription().length())
                .append(' ').append(r.toShortString()).append('\n');
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo c = n.getChild(i, ScreenCursor.PREFETCH);
            if (c != null) outline(c, b, depth + 1, count);
        }
    }

    private static void look(AccessibilityNodeInfo n, Found f, int depth) {
        if (depth > 70 || !n.isVisibleToUser()) return;
        String id = id(n);
        if (id.equals("entry") && n.isEditable()) f.entry = n;
        else if (n.isEditable() && f.field == null) f.field = n;
        if (id.equals("conversations_row_contact_name") || id.equals("contactpicker_row_name")) f.names.add(n);
        if (id.equals("contactpicker_row_name")) f.picker = true;
        if (id.equals("send") && n.isClickable()) f.send = n;
        if (f.search == null && (id.equals("my_search_bar") || id.equals("menuitem_search") || id.equals("search_bar_inner_layout"))) f.search = n;
        if (isVoice(n, id)) f.voice = n;
        if (n.isScrollable()) {
            Rect r = ScreenCursor.boxOf(n);
            long area = (long) r.width() * r.height();
            if (area > f.listArea) { f.listArea = area; f.list = n; }
        }
        for (int i = 0, count = n.getChildCount(); i < count; i++) {
            AccessibilityNodeInfo c = n.getChild(i, ScreenCursor.PREFETCH);
            if (c != null) look(c, f, depth + 1);
        }
    }

    private static boolean isVoice(AccessibilityNodeInfo n, String id) {
        return id.equals("voice_note_btn") || id.equals("voice_note_button")
                || (n.isClickable() && ScreenCursor.clean(n.getContentDescription()).matches("(?i)voice message.*") && !id.contains("row"));
    }

    private static String texts(AccessibilityNodeInfo root, String id) {
        for (AccessibilityNodeInfo n : root.findAccessibilityNodeInfosByViewId(id.contains(":") ? id : root.getPackageName() + ":id/" + id))
            if (n.isVisibleToUser() && n.getText() != null) return n.getText().toString().trim();
        return "";
    }

    /** The name on top of the open chat, or "". */
    static String title(AccessibilityNodeInfo root) {
        String s = texts(root, "conversation_contact_name");
        return s.isEmpty() ? texts(root, "hatch_theme_header_name") : s;
    }

    /** OK on "Share with NAME?", only when it names exactly this chat. */
    static AccessibilityNodeInfo confirm(AccessibilityNodeInfo root, String chat) {
        if (!texts(root, "android:id/message").equals("Share with " + chat + "?")) return null;
        List<AccessibilityNodeInfo> ok = root.findAccessibilityNodeInfosByViewId("android:id/button1");
        return ok.size() == 1 && ok.get(0).isEnabled() && ok.get(0).isVisibleToUser() ? ok.get(0) : null;
    }

    /** Android's own list of the chats WhatsApp offers for sharing. dumpsys hides the addresses, this file has them. */
    static final String SHORTCUTS = "/data/system_ce/0/shortcut_service/packages/com.whatsapp.xml";

    /** Addresses of the chats with exactly this name, out of that file. */
    static List<String> addresses(String xml, String chat) {
        java.util.Set<String> out = new java.util.LinkedHashSet<>();
        java.util.regex.Matcher one = java.util.regex.Pattern.compile("<shortcut ([^>]*)>").matcher(xml);
        while (one.find()) {
            String id = value(one.group(1), "id"), name = value(one.group(1), "title");
            if (id.matches("[0-9-]{3,40}@(s\\.whatsapp\\.net|g\\.us|lid|bot)") && name.trim().equals(chat)) out.add(id);
        }
        return new ArrayList<>(out);
    }

    private static String value(String tag, String name) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?:^| )" + name + "=\"([^\"]*)\"").matcher(tag);
        if (!m.find()) return "";
        java.util.regex.Matcher code = java.util.regex.Pattern.compile("&#(x?)([0-9a-fA-F]+);").matcher(m.group(1));
        StringBuilder b = new StringBuilder();
        while (code.find()) code.appendReplacement(b, java.util.regex.Matcher.quoteReplacement(new String(Character.toChars(Integer.parseInt(code.group(2), code.group(1).isEmpty() ? 10 : 16)))));
        // Emoji may be written as two halves, which join again here.
        return code.appendTail(b).toString().replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&");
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

    private static void back(List<ScreenCursor.Item> out) {
        ScreenCursor.Item it = new ScreenCursor.Item();
        it.key = 4;
        it.label = "Back to chats";
        it.kind = "Phone button";
        it.source = "own";
        out.add(it);
    }

    /** The nearest pressable thing at or above a node. */
    private static AccessibilityNodeInfo press(AccessibilityNodeInfo n) {
        AccessibilityNodeInfo up = n;
        for (int i = 0; i < 9 && up != null; i++, up = up.getParent()) if (up.isClickable()) return up;
        return n;
    }

    private static void list(Found f, List<ScreenCursor.Item> out, ScreenCursor.Shape shape) {
        if (f.field != null && id(f.field).equals("search_input")) { f.picker = false; f.send = null; } // that button asks Meta AI
        shape.view = f.picker || f.send != null ? "pick" : f.field != null ? "search" : "list"; // pick: whom to forward to
        if (f.send != null) out.add(item(f.send, "Send", "Send"));
        AccessibilityNodeInfo search = f.field != null ? f.field : f.search == null ? null : press(f.search);
        String typed = f.field == null || f.field.isShowingHintText() ? "" : ScreenCursor.clean(f.field.getText());
        if (isHint(typed)) typed = "";
        if (search != null) out.add(item(search, typed.isEmpty() ? "Search" : "Search: " + typed, "Search"));
        shape.head = out.size();
        for (AccessibilityNodeInfo n : f.names) {
            String name = ScreenCursor.own(n);
            if (name.isEmpty()) continue;
            AccessibilityNodeInfo row = press(n);
            ScreenCursor.Item it = item(row, name, "Chat");
            it.state = unread(row, 0);
            out.add(it);
        }
        // After a search the results come first; otherwise search does.
        shape.start = f.send == null && !typed.isEmpty() && out.size() > shape.head ? shape.head : 0;
        shape.tail = 0;
        if (f.field != null || f.picker) { back(out); shape.tail = 1; }
    }

    /** The first tab at the bottom, or null on a page without tabs. */
    static AccessibilityNodeInfo chatsTab(AccessibilityNodeInfo root) {
        AccessibilityNodeInfo left = null;
        for (AccessibilityNodeInfo n : root.findAccessibilityNodeInfosByViewId(root.getPackageName() + ":id/navigation_bar_item_icon_container"))
            if (n.isVisibleToUser() && (left == null || ScreenCursor.boxOf(n).left < ScreenCursor.boxOf(left).left)) left = n;
        return left == null ? null : press(left);
    }

    private static AccessibilityNodeInfo bar(AccessibilityNodeInfo n, int depth) {
        if (depth > 40 || !n.isVisibleToUser()) return null;
        if (id(n).equals("action_mode_bar")) return n;
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo c = n.getChild(i, ScreenCursor.PREFETCH), found = c == null ? null : bar(c, depth + 1);
            if (found != null) return found;
        }
        return null;
    }

    /** Whether this window is a list of choices, as under the three dots. */
    static boolean menu(AccessibilityNodeInfo root) { return !texts(root, "title").isEmpty() && bar(root, 0) == null; }

    /** The buttons for a message pressed long, forward first. False when there are none. */
    static boolean actions(AccessibilityNodeInfo root, List<ScreenCursor.Item> out, ScreenCursor.Shape shape) {
        AccessibilityNodeInfo bar = bar(root, 0);
        if (bar == null) return false;
        ScreenCursor.Item cancel = null;
        List<ScreenCursor.Item> all = new ArrayList<>();
        java.util.ArrayDeque<AccessibilityNodeInfo> left = new java.util.ArrayDeque<>(List.of(bar));
        while (!left.isEmpty()) {
            AccessibilityNodeInfo n = left.poll();
            for (int i = 0; i < n.getChildCount(); i++) { AccessibilityNodeInfo c = n.getChild(i, ScreenCursor.PREFETCH); if (c != null && c.isVisibleToUser()) left.add(c); }
            String name = ScreenCursor.own(n);
            if (!n.isClickable() || name.isEmpty()) continue;
            ScreenCursor.Item it = item(n, name, "Action");
            if (id(n).equals("action_mode_close_button")) { cancel = it; it.label = "Cancel"; } else all.add(it);
        }
        // WhatsApp shares no plain text to other apps, so this copies it and does.
        AccessibilityNodeInfo copy = null;
        boolean shares = false;
        for (ScreenCursor.Item it : all) { if (it.label.equals("Copy")) copy = it.node; shares |= it.label.startsWith("Share"); }
        if (copy != null && !shares) all.add(item(copy, SHARE, "Action"));
        all.sort((x, y) -> rank(x.label) - rank(y.label));
        out.addAll(all);
        if (cancel != null) out.add(cancel);
        shape.view = "actions";
        shape.tail = 0;
        note(root, "actions", out);
        return !out.isEmpty();
    }
    static final String SHARE = "Share to an app";
    static int rank(String label) {
        String s = label.toLowerCase(Locale.ROOT);
        return s.startsWith("forward") ? 0 : s.startsWith("share") ? 1 : s.startsWith("reply") ? 2 : s.startsWith("more") ? 3 : 4;
    }

    private static String unread(AccessibilityNodeInfo n, int depth) {
        if (id(n).equals("conversations_row_message_count")) {
            String s = ScreenCursor.clean(n.getText());
            return n.isVisibleToUser() && s.matches("[0-9]+") ? s + " new" : "";
        }
        for (int i = 0; i < n.getChildCount() && depth < 12; i++) {
            AccessibilityNodeInfo c = n.getChild(i);
            String s = c == null ? "" : unread(c, depth + 1);
            if (!s.isEmpty()) return s;
        }
        return "";
    }

    private static void chat(AccessibilityNodeInfo root, Found f, List<ScreenCursor.Item> out, ScreenCursor.Shape shape) {
        shape.view = "chat";
        if (f.list != null) for (int i = 0; i < f.list.getChildCount(); i++) {
            AccessibilityNodeInfo row = f.list.getChild(i, ScreenCursor.PREFETCH);
            if (row == null || !row.isVisibleToUser()) continue;
            Message m = new Message();
            m.read(row, 0);
            String label = m.label();
            if (!label.isEmpty()) out.add(item(row, label, "Message"));
        }
        shape.start = Math.max(0, out.size() - 1); // the newest message
        out.add(item(f.entry, "Write a message", "Text box"));
        shape.tail = 2;
        if (f.voice != null) { out.add(item(f.voice, "Voice message", "Record")); shape.tail++; }
        back(out);
    }

    /** One message row put into words: who, what, when. */
    static final class Message {
        String who = "", time = "";
        boolean mine;
        final StringBuilder text = new StringBuilder(), said = new StringBuilder();

        void read(AccessibilityNodeInfo n, int depth) {
            if (depth > 30 || !n.isVisibleToUser()) return;
            add(id(n), ScreenCursor.clean(n.getText()), ScreenCursor.clean(n.getContentDescription()));
            if (id(n).startsWith("quoted_")) return; // the message being answered
            for (int i = 0; i < n.getChildCount(); i++) {
                AccessibilityNodeInfo c = n.getChild(i, ScreenCursor.PREFETCH);
                if (c != null) read(c, depth + 1);
            }
        }

        void add(String id, String t, String d) {
            if (id.startsWith("quoted_") || id.contains("date_divider") || id.contains("reaction") || id.contains("forward")) return;
            if (id.startsWith("name_in_group")) { if (who.isEmpty()) who = t; return; }
            if (id.equals("date")) { time = t; return; }
            if (id.equals("status")) { mine = true; return; }
            if (id.startsWith("message_text") || id.startsWith("caption")) { if (!t.isEmpty() && text.indexOf(t) < 0) join(text, t); return; }
            String s = t.isEmpty() ? d : t;
            if (!s.isEmpty() && said.indexOf(s) < 0 && said.length() < 120) join(said, s);
        }

        private static void join(StringBuilder b, String s) { b.append(b.length() == 0 ? "" : ", ").append(s); }

        String label() {
            String what = text.length() > 0 ? text.toString() : said.toString();
            if (what.isEmpty()) return "";
            String from = mine ? "You: " : who.isEmpty() ? "" : who + ": ";
            if (what.length() > MAX) what = what.substring(0, MAX) + "…";
            return from + what + (time.isEmpty() ? "" : " · " + time.toLowerCase(Locale.ROOT));
        }
    }
}
