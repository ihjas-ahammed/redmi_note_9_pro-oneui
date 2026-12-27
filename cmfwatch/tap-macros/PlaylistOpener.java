package dev.local.macros;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.UiAutomation;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;

/**
 * Root helper: opens a playlist in Spotify by its link and presses its big Play button, as you would. Spotify takes a
 * certain playlist from no other app. Prints ok, playing (it already was) or missing, then the package that was in front.
 */
public final class PlaylistOpener {
    /** The page's own button, never the one in the bar of the current song. */
    static boolean button(String description, String id) {
        return !id.endsWith("play_pause_button") && description.toLowerCase(java.util.Locale.ROOT).matches("(shuffle play|play|pause) (playlist|mix|radio|liked songs|collection|album)");
    }

    private static AccessibilityNodeInfo find(AccessibilityNodeInfo n, int depth) {
        if (n == null || depth > 60) return null;
        if (n.isVisibleToUser() && button(String.valueOf(n.getContentDescription()), String.valueOf(n.getViewIdResourceName()))) return n;
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo f = find(n.getChild(i), depth + 1);
            if (f != null) return f;
        }
        return null;
    }

    public static void main(String[] a) throws Exception {
        if (!a[0].matches("spotify:playlist:[0-9A-Za-z]{22}")) System.exit(2);
        String said = "missing", was = "";
        UiAutomation ui = ScreenCursor.connect();
        try {
            AccessibilityServiceInfo info = ui.getServiceInfo();
            info.flags |= AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS | AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
                    | AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS;
            ui.setServiceInfo(info);
            AccessibilityNodeInfo front = ui.getRootInActiveWindow();
            if (front != null) was = String.valueOf(front.getPackageName());
            Root.sh("am start -a android.intent.action.VIEW -d " + a[0] + " -p com.spotify.music");
            long until = SystemClock.uptimeMillis() + 9000;
            AccessibilityNodeInfo hit = null;
            int same = 0;
            Rect last = new Rect(), box = new Rect();
            while (SystemClock.uptimeMillis() < until && same < 2) { // where it is twice: the page has settled
                Thread.sleep(250);
                ui.clearCache();
                AccessibilityNodeInfo root = ui.getRootInActiveWindow();
                hit = root == null || !"com.spotify.music".contentEquals(root.getPackageName()) ? null : find(root, 0);
                if (hit == null) { same = 0; continue; }
                hit.getBoundsInScreen(box);
                same = box.equals(last) ? same + 1 : 0;
                last.set(box);
            }
            if (hit != null) {
                if (String.valueOf(hit.getContentDescription()).toLowerCase(java.util.Locale.ROOT).startsWith("pause")) said = "playing";
                else {
                    Root.sh("input tap " + box.centerX() + " " + box.centerY());
                    said = "ok";
                }
            }
        } finally {
            try { UiAutomation.class.getMethod("disconnect").invoke(ui); } catch (Exception ignored) {}
            System.out.println("opener " + said + " " + was);
            System.out.flush();
        }
        System.exit(0);
    }
}
