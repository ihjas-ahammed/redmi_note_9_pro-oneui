package dev.local.macros;

import android.app.UiAutomation;
import android.os.Bundle;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import java.nio.file.Files;
import android.view.accessibility.AccessibilityNodeInfo;
import java.io.File;
import java.io.IOException;
import java.util.Properties;

/** Deliver this watch session to the configured WhatsApp bot: a voice clip by default, or typed dictation. */
final class Miles implements AutoCloseable {
    static final String KEY = "milesjid";
    private static final String PKG = "com.whatsapp";
    private final HandlerThread callbacks = new HandlerThread("miles-ui");
    private final UiAutomation ui;

    /** "1" keeps typed dictation. By default dial 35 sends a voice clip. */
    static final String TEXT = "milestext";

    static boolean enabled(Properties m) { return m.containsKey(KEY); }
    static boolean voice(Properties m) { return enabled(m) && !"1".equals(m.getProperty(TEXT)); }

    static boolean canPublish(boolean hangup, boolean cancelled, boolean sound, long millis) {
        return hangup && !cancelled && sound && millis >= 700;
    }

    static String address(Properties m) throws IOException {
        String jid = m.getProperty(KEY, "");
        if (!jid.matches("[0-9]{1,20}@bot")) throw new IOException("Invalid Miles address");
        return jid;
    }

    Miles() throws Exception {
        callbacks.start();
        try {
            Object connection = Class.forName("android.app.UiAutomationConnection").getConstructor().newInstance();
            ui = UiAutomation.class.getConstructor(Looper.class, Class.forName("android.app.IUiAutomationConnection"))
                    .newInstance(callbacks.getLooper(), connection);
            UiAutomation.class.getMethod("connect", int.class).invoke(ui,
                    UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES);
        } catch (Exception e) {
            callbacks.quitSafely();
            throw e;
        }
    }

    private static AccessibilityNodeInfo find(AccessibilityNodeInfo root, String id) {
        var nodes = root.findAccessibilityNodeInfosByViewId(PKG + ":id/" + id);
        return nodes.size() == 1 && nodes.get(0).isVisibleToUser() ? nodes.get(0) : null;
    }

    // KeyguardManager needs application shared memory unavailable to app_process on One UI.
    private static boolean unlocked() throws Exception {
        String state = Root.sh("dumpsys window policy | grep -A2 KeyguardServiceDelegate");
        return state.contains("showing=false") && state.contains("inputRestricted=false");
    }

    private AccessibilityNodeInfo chat() {
        ui.clearCache();
        var root = ui.getRootInActiveWindow();
        if (root == null || !PKG.equals(String.valueOf(root.getPackageName()))) return null;
        var name = find(root, "hatch_theme_header_name");
        return name != null && "Miles".equals(String.valueOf(name.getText())) ? root : null;
    }

    private boolean ready() {
        var root = chat();
        if (root == null || find(root, "send") != null) return false;
        var entry = find(root, "entry");
        var button = find(root, "voice_note_btn");
        if (entry == null || button == null || !button.isEnabled()) return false;
        // This build exposes the empty hint as ordinary text.
        if (!"Message".equals(String.valueOf(entry.getText()))
                || !String.valueOf(button.getContentDescription()).startsWith("Voice message")) return false;
        return entry.isEditable();
    }

    void open(Properties m) throws Exception {
        String jid = address(m);
        var context = ReplayPower.context();
        if (!context.getSystemService(PowerManager.class).isInteractive())
            Root.sh("input keyevent KEYCODE_WAKEUP");
        if (!unlocked())
            throw new IOException("Unlock the phone first");
        String result = Root.sh("am start -W -n com.whatsapp/.Conversation -a com.whatsapp.Conversation --es jid " + jid);
        if (!result.contains("Status: ok")) throw new IOException("Could not open Miles");
        long until = now() + 5000;
        while (now() < until) {
            Thread.sleep(150);
            if (ready() && PKG.equals(Root.focusedPackage()) && unlocked() && ready()) return;
        }
        throw new IOException("Miles chat or empty composer unavailable");
    }

    private static long now() { return SystemClock.elapsedRealtime(); }

    private static boolean type(AccessibilityNodeInfo field, String text) {
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
        return field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
    }

    static boolean canSend(boolean hangup, String transcript, String draft, boolean sameChat) {
        return hangup && sameChat && !transcript.trim().isEmpty() && transcript.equals(draft);
    }

    void compose(String text, File hangup, boolean preview) throws Exception {
        if (text.trim().isEmpty() || !ready()) throw new IOException("Composer unavailable");
        var root = chat();
        var field = root == null ? null : find(root, "entry");
        if (field == null || !"Message".equals(String.valueOf(field.getText())) || !type(field,text))
            throw new IOException("Cannot type message");
        System.out.println("Typed dictation");
        try {
            for (int i=0; i<20; i++) {
                Thread.sleep(100);
                root = chat();
                if (root == null) break;
                field = find(root, "entry");
                var send = find(root, "send");
                if (field == null || !text.equals(String.valueOf(field.getText()))) break;
                if (send == null || !send.isEnabled() || !send.isClickable()) continue;
                if (preview) {
                    System.out.println("Verified draft and Send control");
                    return;
                }
                if (!unlocked() || !PKG.equals(Root.focusedPackage())) break;
                root = chat();
                if (root == null) break;
                field = find(root, "entry");
                send = find(root, "send");
                if (field == null || send == null || !canSend(hangup.exists(),text,
                        String.valueOf(field.getText()),send.isEnabled() && send.isClickable())) break;
                if (!send.performAction(AccessibilityNodeInfo.ACTION_CLICK)) break;
                System.out.println("Pressed Send once");
                for (int j=0; j<15; j++) {
                    Thread.sleep(75);
                    if (ready() && PKG.equals(Root.focusedPackage())) {
                        Root.sh("input keyevent KEYCODE_HOME");
                        System.out.println("Composer cleared, returned Home");
                        return;
                    }
                }
                throw new IOException("Send unconfirmed. Check WhatsApp");
            }
            throw new IOException("Send unavailable or draft changed");
        } finally {
            if (preview) {
                root = chat();
                field = root == null ? null : find(root, "entry");
                if (field != null && text.equals(String.valueOf(field.getText())) && type(field,""))
                    System.out.println("Cleared test draft");
            }
        }
    }

    /** The clip MilesAudio finished for this session, or null. */
    static File clip(String token) {
        for (String ext : new String[]{".ogg", ".m4a"}) {
            File f = new File("/data/data/dev.local.macros/files/miles/" + token + ext);
            if (f.isFile() && f.length() > 0) return f;
        }
        return null;
    }

    private AccessibilityNodeInfo shareDialog() {
        ui.clearCache();
        var root = ui.getRootInActiveWindow();
        if (root == null || !PKG.equals(String.valueOf(root.getPackageName()))) return null;
        var msg = root.findAccessibilityNodeInfosByViewId("android:id/message");
        var ok = root.findAccessibilityNodeInfosByViewId("android:id/button1");
        if (msg.size() != 1 || ok.size() != 1) return null;
        // Only the exact recipient: never confirm a share to anyone else.
        if (!"Share with Miles?".equals(String.valueOf(msg.get(0).getText()))) return null;
        var button = ok.get(0);
        return "OK".equals(String.valueOf(button.getText())) && button.isEnabled() && button.isVisibleToUser() ? button : null;
    }

    /** Share the clip to the Miles chat and confirm WhatsApp's "Share with Miles?" once. */
    void share(Properties m, File clip) throws Exception {
        String jid = address(m);
        var context = ReplayPower.context();
        if (!context.getSystemService(PowerManager.class).isInteractive())
            Root.sh("input keyevent KEYCODE_WAKEUP");
        if (!unlocked()) throw new IOException("Unlock the phone first");
        String result = Root.sh("am start -W -n dev.local.macros/.MilesShare --es clip " + clip.getName() + " --es jid " + jid);
        if (!result.contains("Status: ok")) throw new IOException("Could not share to WhatsApp");
        long until = now() + 8000;
        while (now() < until) {
            Thread.sleep(150);
            var ok = shareDialog();
            if (ok == null || !unlocked()) continue;
            if (!ok.performAction(AccessibilityNodeInfo.ACTION_CLICK)) throw new IOException("OK rejected");
            System.out.println("Confirmed share with Miles");
            for (int j = 0; j < 40; j++) {
                Thread.sleep(150);
                if (chat() != null) {
                    Thread.sleep(1500); // let WhatsApp copy the clip before leaving
                    Root.sh("input keyevent KEYCODE_HOME");
                    System.out.println("Voice note sent, returned Home");
                    return;
                }
            }
            throw new IOException("Share confirmed, chat not shown. Check WhatsApp");
        }
        throw new IOException("WhatsApp share dialog for Miles not found");
    }

    static void run(Properties m) throws Exception {
        File session = Root.session;
        if (session == null || !session.getName().startsWith("macro-note-"))
            throw new IOException("Missing watch dictation session");
        File hangup = new File(session + ".hangup");
        File transcript = new File(session + ".text");
        Root.STOP.delete();
        try {
            while (session.exists()) {
                if (Root.STOP.exists()) throw new IOException("Dictation stopped");
                if (!session.setLastModified(System.currentTimeMillis())) break;
                Thread.sleep(250);
            }
            if (!hangup.exists()) throw new IOException("No watch hang-up");
            if (voice(m)) {
                long wait = now()+10000;
                File clip = null;
                while ((clip = clip(session.getName())) == null && now()<wait) Thread.sleep(60);
                if (clip == null || Root.STOP.exists() || !hangup.exists())
                    throw new IOException("No voice clip recorded or session stopped");
                System.out.println("Voice clip " + clip.length()/1024 + " KB");
                try (Miles miles = new Miles()) { miles.share(m, clip); }
                return;
            }
            long deadline = now()+12000;
            while (!transcript.exists() && now()<deadline) Thread.sleep(60);
            if (!transcript.exists()) throw new IOException("No dictation received");
            String[] packet = Files.readString(transcript.toPath()).split("\n",2);
            transcript.delete();
            if (packet.length != 2 || !packet[0].matches("google|local")) throw new IOException("Invalid dictation");
            System.out.println("Speech provider: " + packet[0]);
            String text = packet[1].trim();
            if (text.isEmpty() || Root.STOP.exists()) throw new IOException("Empty or stopped dictation");
            try (Miles miles = new Miles()) {
                miles.open(m);
                miles.compose(text, hangup, false);
            }
        } finally {
            hangup.delete();
            transcript.delete();
        }
    }

    @Override public void close() throws Exception {
        try { UiAutomation.class.getMethod("disconnect").invoke(ui); }
        finally { callbacks.quitSafely(); }
    }
}
