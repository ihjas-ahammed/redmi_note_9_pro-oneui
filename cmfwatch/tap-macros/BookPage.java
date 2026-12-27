package dev.local.macros;

import android.app.UiAutomation;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Root helper for dial 44: lists the books in Play Books and reads the open page. Play Books keeps the words of the
 * page it shows in a text view for screen readers, so nothing is guessed from the picture.
 * "list" answers "B", then per book its id, title and percent read. "open ID" answers with the page being read,
 * "next ID" and "prev ID" turn it first: "P", 1 if the page changed, its description, its text. "E" is a problem.
 * All values are in base64 and separated by tabs. Nothing is written down.
 */
public final class BookPage {
    static final String SOCKET = "tapmacros_books", APP = "com.google.android.apps.books";
    private static final String DB = "/data/data/" + APP + "/databases/books.db";
    private UiAutomation ui;

    private static final class Page {
        String text = "", about = "";
        boolean same(Page p) { return p != null && text.equals(p.text) && about.equals(p.about); }
    }

    public static void main(String[] a) throws Exception {
        BookPage b = new BookPage();
        try {
            if (a.length > 1 && a[0].equals("test")) b.test(a[1]);
            else HelperLink.serve(SOCKET, Integer.parseInt(a[0]), () -> {}, b::handle);
        } finally {
            try { if (b.ui != null) UiAutomation.class.getMethod("disconnect").invoke(b.ui); } catch (Exception ignored) {}
            System.exit(0);
        }
    }

    /** Lengths and timings only, never a title or a word. */
    private void test(String steps) throws Exception {
        List<String[]> all = books();
        System.out.println("books " + all.size());
        if (all.isEmpty()) return;
        for (String s : ("open," + steps).split(",")) {
            long t = SystemClock.uptimeMillis();
            String[] r = handle(s + " " + all.get(0)[0]).split("\t", -1);
            System.out.print(s + " " + (SystemClock.uptimeMillis() - t) + " ms " + r[0]);
            if (r[0].equals("P")) {
                String text = text(r[3]);
                System.out.print(" changed=" + r[1] + " about=" + text(r[2]).replaceAll("\\p{Lu}", "X").replaceAll("\\p{Ll}", "x") + " letters=" + text.length()
                        + " lines=" + Lines.wrap(text).size() + " id=" + Integer.toHexString(text.hashCode()));
            } else System.out.print(" " + text(r[1]));
            System.out.println();
        }
    }

    static String pack(String s) { return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8)); }
    static String text(String s) { return new String(Base64.getDecoder().decode(s), StandardCharsets.UTF_8); }

    private String handle(String line) {
        try {
            if (line.equals("list")) {
                StringBuilder b = new StringBuilder("B");
                for (String[] book : books()) for (String s : book) b.append('\t').append(pack(s));
                return b.toString();
            }
            String[] p = line.split(" ", 2);
            if (p.length < 2 || !p[1].matches("[A-Za-z0-9_-]{4,40}")) return "E\t" + pack("Unknown book");
            Page before = page();
            if (p[0].equals("open") || before == null) before = open(p[1]);
            if (before == null) return "E\t" + pack("The page did not open");
            if (p[0].equals("open")) return reply(before, true);
            Page now = turn(before, p[0].equals("next"));
            return reply(now, !now.same(before));
        } catch (Exception e) {
            e.printStackTrace();
            return "E\t" + pack("Could not read Play Books");
        }
    }

    private static String reply(Page p, boolean changed) { return "P\t" + (changed ? 1 : 0) + "\t" + pack(p.about) + "\t" + pack(p.text); }

    // ---- the library

    /** Latest read first. Works on a copy, so Play Books' own file is never touched. */
    private static List<String[]> books() throws Exception {
        List<String[]> out = new ArrayList<>();
        File dir = new File("/data/local/tmp/tapmacros-books");
        try {
            Root.sh("umask 077; rm -rf " + dir + "; mkdir " + dir + " && for x in '' -wal -journal; do [ -f " + DB + "$x ] && cp " + DB + "$x " + dir + "/books.db$x; done");
            try (SQLiteDatabase d = SQLiteDatabase.openDatabase(dir + "/books.db", null, SQLiteDatabase.OPEN_READWRITE | SQLiteDatabase.NO_LOCALIZED_COLLATORS);
                 Cursor c = d.rawQuery("select v.volume_id, v.title, max(coalesce(s.reading_progress, 0)) from volumes v left join volume_states s "
                         + "on s.volume_id = v.volume_id and s.account_name = v.account_name group by v.volume_id "
                         + "order by max(max(coalesce(s.last_access, 0), coalesce(s.last_local_access, 0))) desc", null)) {
                while (c.moveToNext()) {
                    double read = c.getDouble(2);
                    out.add(new String[]{c.getString(0), ScreenCursor.clean(c.getString(1)), Long.toString(Math.round(read <= 1 ? read * 100 : read))});
                }
            }
        } finally { Root.sh("rm -rf " + dir); }
        return out;
    }

    // ---- the page

    private AccessibilityNodeInfo find(AccessibilityNodeInfo root, String id) {
        List<AccessibilityNodeInfo> all = root.findAccessibilityNodeInfosByViewId(APP + ":id/" + id);
        return all.isEmpty() ? null : all.get(0);
    }

    private AccessibilityNodeInfo reader() throws Exception {
        if (ui == null) {
            ui = ScreenCursor.connect();
            android.accessibilityservice.AccessibilityServiceInfo f = ui.getServiceInfo();
            f.flags |= android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
                    | android.accessibilityservice.AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
                    | android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
            ui.setServiceInfo(f);
            Thread.sleep(200);
        }
        ui.clearCache();
        AccessibilityNodeInfo root = ui.getRootInActiveWindow();
        if (root == null || !APP.contentEquals(root.getPackageName() == null ? "" : root.getPackageName())) { // the shade may be over it
            root = null;
            for (AccessibilityWindowInfo w : ui.getWindows()) {
                AccessibilityNodeInfo r = w.getType() == AccessibilityWindowInfo.TYPE_APPLICATION ? w.getRoot() : null;
                if (r != null && APP.contentEquals(r.getPackageName() == null ? "" : r.getPackageName())) root = r;
            }
        }
        return root != null && find(root, "book_view") != null ? root : null;
    }

    /** The page on the screen, or null when no book is open there. */
    private Page page() throws Exception {
        AccessibilityNodeInfo root = reader();
        if (root == null) return null;
        Page p = new Page();
        StringBuilder text = new StringBuilder();
        for (String id : new String[]{"left_page", "right_page"}) { // two pages when the phone is turned
            AccessibilityNodeInfo n = find(root, id);
            if (n != null && n.getText() != null) text.append(text.length() > 0 ? " " : "").append(n.getText());
        }
        p.text = text.toString();
        AccessibilityNodeInfo view = find(root, "book_view");
        p.about = view == null ? "" : ScreenCursor.clean(view.getContentDescription());
        return p;
    }

    private Page open(String id) throws Exception {
        Root.sh("am start -a android.intent.action.VIEW -d 'https://play.google.com/books/reader?id=" + id + "' -p " + APP);
        Page p = null;
        long until = SystemClock.uptimeMillis() + 15000, seen = 0;
        while (SystemClock.uptimeMillis() < until) {
            Thread.sleep(150);
            Page now = page();
            if (now == null) continue;
            if (seen == 0) seen = SystemClock.uptimeMillis();
            // Settled once two looks agree. A page of pictures has no words, so give those longer.
            if (now.same(p) && (!now.text.trim().isEmpty() || SystemClock.uptimeMillis() - seen > 5000)) return now;
            p = now;
        }
        return p;
    }

    private Page turn(Page before, boolean forward) throws Exception {
        AccessibilityNodeInfo root = reader(), view = root == null ? null : find(root, "book_view");
        if (view == null) return before;
        if (!view.performAction(forward ? AccessibilityNodeInfo.ACTION_SCROLL_FORWARD : AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)) return before;
        long start = SystemClock.uptimeMillis();
        Page last = before;
        while (SystemClock.uptimeMillis() - start < 3000) {
            Thread.sleep(60);
            Page now = page();
            if (now == null) continue;
            // The description and the words may change one after the other, so wait until they stand still.
            if (!now.same(before) && now.same(last) && (!now.text.equals(before.text) || SystemClock.uptimeMillis() - start > 1500)) return now;
            last = now;
        }
        return last;
    }
}
