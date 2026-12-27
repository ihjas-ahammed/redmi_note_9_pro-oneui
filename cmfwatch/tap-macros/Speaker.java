package dev.local.macros;

import android.content.Context;
import android.media.*;
import android.os.*;
import android.util.Log;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Where a mode's sound and microphone are: earbuds first, then the watch, the phone never without asking. Earbuds need
 * nothing for sound and are switched to by needMic() for recording. For the watch only its own Assistant button works (AssistantMic), so
 * whoever needs it asks with need(). While that waits, no card is posted and the mode ignores the crown: you are finding
 * your way to Assistant on the watch, and each notification would throw you out of there. Main thread only.
 */
final class Speaker {
    private static final long WAIT = 60000;
    // The watch hangs up after 0.55 s when it did not ask for the link, so an open one counts only after this.
    private static final long SURE = 700;
    private final WatchCard card;
    private final AssistantMic mic;
    private final AudioManager audio;
    private final String apk;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private Runnable opened, gaveUp;
    private long since, until;
    private boolean closed;

    Speaker(Context c, WatchCard card) {
        this.card = card;
        mic = new AssistantMic(c);
        apk = c.getApplicationInfo().sourceDir;
        audio = c.getSystemService(AudioManager.class);
        io.execute(() -> {
            try { mic.arm(); }
            catch (Exception e) {
                Log.w("Speaker", e);
                main.post(() -> { if (!closed) card.show("Watch sound problem", "Assistant may not open it", true); });
            }
        });
    }

    boolean open() { return mic.input() != null; }
    boolean waiting() { return opened != null; }

    /** Runs yes once the link is there, now or after Assistant was pressed; no after a minute without. why: ends "Press Assistant on the watch …". */
    void need(String why, Runnable yes, Runnable no) {
        if (closed) return;
        if (headphones() || open()) { yes.run(); return; }
        opened = yes;
        gaveUp = no;
        since = 0;
        until = SystemClock.elapsedRealtime() + WAIT;
        card.last("Press Assistant", "on the watch " + why + ". The crown rests until then");
        main.removeCallbacks(tick);
        main.post(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (closed || opened == null) return;
            long now = SystemClock.elapsedRealtime();
            if (!open()) since = 0; else if (since == 0) since = now;
            boolean ears = headphones(); // put in meanwhile
            boolean there = ears || since != 0 && now - since >= SURE;
            if (!there && (now < until || since != 0)) { main.postDelayed(this, 150); return; }
            Runnable next = there ? opened : gaveUp;
            opened = gaveUp = null;
            card.awake();
            if (ears) card.show("On your earbuds", "Assistant is not needed", true);
            else if (there) card.show("Watch sound ON", "Speaker and mic are locked in", true);
            Log.w("Speaker", there ? "open" : "not pressed");
            next.run();
        }
    };

    // ---- the earbuds' microphone

    private static volatile boolean earMic;
    /** For AssistantMic.input(): the earbuds' microphone was opened from here. */
    static boolean earMic() { return earMic; }

    private AudioDeviceInfo earSco() {
        for (AudioDeviceInfo d : audio.getAvailableCommunicationDevices())
            if (d.getType() == AudioDeviceInfo.TYPE_BLUETOOTH_SCO && !String.valueOf(d.getProductName()).contains("Watch")) return d;
        return null;
    }

    /** Like need(), for recording: opens the earbuds' microphone when they are in and have one, else the watch's. */
    void needMic(String why, Runnable yes, Runnable no) {
        if (closed) return;
        if (!headphones()) { need(why, yes, no); return; }
        io.execute(() -> {
            boolean ok = false;
            try {
                if (earSco() == null) AdbShell.run("CLASSPATH=" + apk + " app_process /system/bin dev.local.macros.Root headset"); // the watch was the active one
                AudioDeviceInfo d = null;
                for (int i = 0; i < 20 && (d = earSco()) == null; i++) Thread.sleep(100);
                if (d != null && audio.setCommunicationDevice(d)) {
                    earMic = true;
                    for (int i = 0; i < 40 && !(ok = mic.input() != null); i++) Thread.sleep(100);
                    if (!ok) shutEars();
                }
            } catch (Exception e) { Log.w("Speaker", e); }
            Log.w("Speaker", "earbuds mic " + ok);
            boolean open = ok;
            main.post(() -> {
                if (closed) { shutEars(); return; }
                if (open) yes.run();
                else { card.show("No earbuds mic", "They did not open it", true); no.run(); }
            });
        });
    }

    private void shutEars() { if (earMic) { earMic = false; audio.clearCommunicationDevice(); } }
    /** The recording is over: music on the earbuds is itself again. The watch's link is left alone. */
    void micDone() { shutEars(); }

    /** Earbuds or wired: sound there bothers nobody. */
    boolean headphones() {
        for (AudioDeviceInfo d : audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
            int t = d.getType();
            if ((t == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || t == AudioDeviceInfo.TYPE_BLE_HEADSET || t == AudioDeviceInfo.TYPE_WIRED_HEADSET
                    || t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || t == AudioDeviceInfo.TYPE_USB_HEADSET)
                    && !String.valueOf(d.getProductName()).contains("Watch")) return true;
        }
        return false;
    }

    /** The link itself stays as long as music plays through it or something records. */
    void close() {
        closed = true;
        opened = gaveUp = null;
        main.removeCallbacksAndMessages(null);
        shutEars();
        io.execute(mic::release);
        if (headphones() && earSco() == null && !open()) io.execute(() -> { // calls belong on the earbuds again
            try { AdbShell.run("CLASSPATH=" + apk + " app_process /system/bin dev.local.macros.Root headset"); }
            catch (Exception e) { Log.w("Speaker", e); }
        });
        io.shutdown();
    }
}
