package dev.local.macros;

import android.content.Context;
import android.os.*;
import android.util.Log;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Dial 66: move through what is on the screen and press it. When a text box is open with its keyboard, the crown
 * types instead. ScreenCursor does the reading and pressing as root; this side keeps the state and the watch card.
 */
final class ScrollMode implements WatchMode {
    private static final int SHORT = 22;
    private final Context c;
    private final WatchCard card;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final AtomicInteger turns = new AtomicInteger();
    private final HelperLink helper;
    private final Screen screen;
    private Speller speller; // non-null while typing; main thread only
    private String field = "", original = "";
    private long checked;
    private java.util.List<Apps.App> apps; // non-null on the home screen or with the screen off
    private int app;
    private final boolean stay; // test only: keep the app list whatever is on the screen
    private volatile boolean closed;
    private boolean loading, awakeNow;
    private final Crown crown;
    private WatchCall call; // non-null while a recording runs through the watch
    private final Runnable single = () -> {
        if (closed || speller != null || apps != null) return;
        ask("click");
        main.postDelayed(() -> { if (!closed && !this.recording && speller == null && apps == null) ask("rec"); }, 1000);
    };

    ScrollMode(Context c, String channel, boolean stay, Crown crown) {
        this.crown = crown;
        this.c = c;
        this.stay = stay;
        screen = new Screen(c);
        helper = new HelperLink(c, ScreenCursor.class, ScreenCursor.SOCKET, Apps.home(c));
        card = new WatchCard(c, channel, "Scroll mode ON", "Turn to pick · click opens · hold or dial 66 to exit");
        awakeNow = usable();
        new Thread(() -> Typing.prepare(c), "words").start();
        if (stay || !awakeNow) showApps(); else ask("move 0");
    }

    private boolean usable() { return screen.usable(); }

    // ---- the app list, for when no app is open

    private void showApps() {
        if (apps != null || loading) return;
        loading = true;
        speller = null;
        new Thread(() -> {
            java.util.List<Apps.App> all = Apps.list(c);
            main.post(() -> {
                loading = false;
                if (closed) return;
                apps = all;
                app = 0;
                checked = SystemClock.elapsedRealtime();
                card(false);
            });
        }, "apps").start();
    }

    private void card(boolean now) {
        if (apps.isEmpty()) card.show("No apps", "Dial 66 to exit", now);
        else card.show(apps.get(app).name, (app + 1) + "/" + apps.size() + " · hold opens · dial 66 exits", now);
    }

    /** Wakes the phone if needed and brings the app to the front as it was left. */
    private void open(Apps.App a) {
        card.show("Opening " + a.name, "Dial 66 to exit", true);
        io.execute(() -> {
            try {
                if (!screen.prepare()) {
                    main.post(() -> { if (!closed) card.show("Lock screen stayed on", LockWidget.skipping(c) ? "Hold again to retry " + a.name : "Set your lock widget to OFF, then hold again", true); });
                    return;
                }
                AdbShell.run(Root.launchCommand(a.open.getPackageName(), a.open.getClassName(), false) + " >/dev/null 2>&1; sleep 1.2");
                main.post(() -> { if (!closed) { apps = null; ask("move 0"); } });
            } catch (Exception e) {
                Log.w("ScrollMode", e);
                main.post(() -> { if (!closed) card.show("Not opened", a.name, true); });
            }
        });
    }

    // ---- recording through the watch

    private boolean recording, paused; // recording goes on with the phone's own microphone when there is no call
    private int muted = WatchMic.UNKNOWN, quiet;
    private final Runnable poll = this::poll;

    /** The app already records. Calls the watch, so that its microphone is used, Mute pauses and End finishes. */
    private void startCall() {
        recording = true;
        paused = false;
        muted = WatchMic.UNKNOWN;
        quiet = 0;
        card.show("Recording", "Calling the watch to use its microphone", true);
        try {
            call = new WatchCall(c, new WatchCall.Events() {
                // WhatsApp refuses to start during a call, so it starts first. See whether it went on.
                @Override public void ready() { main.postDelayed(() -> { if (!closed && call != null) ask("still"); }, 700); }
                @Override public void ended(boolean hungUp, boolean wasReady) {
                    call = null;
                    if (!recording) return;
                    if (hungUp) finish();
                    else if (!wasReady) phoneMic("The watch call did not connect");
                    else { paused = true; ask("pause"); } // a lost link must never send anything
                }
            });
        } catch (IOException e) {
            Log.w("ScrollMode", e);
            call = null;
            phoneMic("No watch call: " + e.getMessage());
        }
        main.postDelayed(poll, 1500);
    }

    private void phoneMic(String why) { card.show("Phone mic records", why + " · click pauses · hold finishes", true); }

    private void finish() {
        recording = false;
        main.removeCallbacks(poll);
        ask("end");
    }

    private void poll() {
        if (closed || !recording) return;
        ask("rec");
        main.postDelayed(poll, 600);
    }

    private void pause(boolean on) {
        if (paused == on) return;
        paused = on;
        quiet = 0;
        ask(on ? "pause" : "resume");
    }

    private void recorder(String command, boolean on, int mic) {
        if (command.equals("voice")) {
            if (on) startCall(); else card.show("Not recording", "WhatsApp did not start", true);
            return;
        }
        if (!recording) { if (on && command.equals("rec")) startCall(); return; } // a button just pressed began a recording
        if (command.equals("still")) {
            if (call == null) return;
            if (on) { ask("mic"); card.show("Recording", "Watch mic · Mute or click pauses · End or hold finishes", true); return; }
            // The app stopped for the call. End that, and go on with the phone's microphone.
            Log.w("ScrollMode", "the app does not record during the watch call");
            call.stop();
            call = null;
            quiet = 0;
            paused = true;
            main.postDelayed(() -> { if (!closed && recording) { pause(false); phoneMic("This app stops for the watch call"); } }, 900);
            return;
        }
        if (call != null && mic != WatchMic.UNKNOWN && mic != muted) {
            boolean first = muted == WatchMic.UNKNOWN;
            muted = mic;
            if (!first || mic == WatchMic.MUTED) pause(mic == WatchMic.MUTED);
        }
        // Finished on the phone: give the watch back. While the call connects the app may drop out for a moment.
        quiet = on || paused ? 0 : quiet + 1;
        if (quiet >= 5) {
            recording = false;
            if (call != null) { call.stop(); call = null; }
            main.removeCallbacks(poll);
            ask("move 0");
        }
    }

    /** Turns that arrive while the helper is busy are added up, so a fast spin never queues. */
    @Override public void turn(int step) {
        if (recording) return;
        if (apps == null && !usable()) { showApps(); return; }
        if (main.hasCallbacks(single)) { main.removeCallbacks(single); single.run(); } // clicked, then turned: that was one click
        if (apps != null) {
            if (!apps.isEmpty()) app = Math.floorMod(app + step, apps.size());
            card(false);
            long now = SystemClock.elapsedRealtime();
            if (!stay && now - checked > 2000 && usable()) { checked = now; ask("home"); } // an app may have been opened on the phone
            return;
        }
        if (speller != null) {
            speller.turn(step);
            write(false);
            long now = SystemClock.elapsedRealtime();
            if (now - checked > 2000) { checked = now; ask("check"); } // the box may have been closed on the phone
            return;
        }
        turns.addAndGet(step);
        io.execute(() -> {
            int n = turns.getAndSet(0);
            if (n != 0) command("move " + n);
        });
    }

    @Override public void click(int count) {
        if (recording) { if (count == 1) pause(!paused); return; }
        if (apps != null) { card(true); return; } // opening an app takes a hold
        if (!usable()) { showApps(); return; }
        if (speller != null && count == 2) {
            boolean erased = speller.back();
            put();
            if (erased) write(true); else { speller = null; ask("hide"); } // nothing to erase: close the keyboard
            return;
        }
        if (speller != null && count == 3) { cancel(); return; }
        if (speller == null) { // wait a moment, since a double click means Back
            main.removeCallbacks(single);
            if (count == 1) main.postDelayed(single, crown.settles(SystemClock.elapsedRealtime()));
            else if (count == 2) ask("back");
            return;
        }
        if (count > 3) return;
        switch (speller.click()) {
            case SEND: if (speller.typed) send(); else write(true); break;
            case LEAVE: speller = null; ask("hide"); break;
            default: put(); write(true);
        }
    }

    @Override public void notDouble() { if (speller != null) { speller.restore(); put(); } }

    /** Puts the box back as it was and closes the keyboard. */
    private void cancel() {
        speller = null;
        ask("set " + Base64.getEncoder().encodeToString(original.getBytes(StandardCharsets.UTF_8)));
        ask("hide");
    }

    /** In the app list, holding opens the app. While typing it sends. Otherwise it exits. */
    @Override public boolean hold() {
        if (recording) { if (call != null) call.hangUp(); else finish(); return false; }
        if (apps != null) { if (!apps.isEmpty()) open(apps.get(app)); return false; }
        if (speller == null || !speller.typed || speller.text().trim().isEmpty()) return true;
        send();
        return false;
    }

    private void write(boolean now) { card.show(speller.line(), field + " · click adds · hold sends", now); }

    private void put() { ask("set " + Base64.getEncoder().encodeToString(speller.text().getBytes(StandardCharsets.UTF_8))); }

    private void send() {
        ask("send");
    }

    private void ask(String command) { if (!closed) io.execute(() -> command(command)); }

    private void command(String command) {
        if (closed) return;
        try {
            String reply = helper.ask(command);
            main.post(() -> { if (!closed) handle(command, reply); });
        } catch (Exception e) {
            Log.w("ScrollMode", e);
            helper.close();
            main.post(() -> { if (!closed) { speller = null; card.show("Scroll mode problem", "Could not read the screen. Try again.", true); } });
        }
    }

    private void handle(String command, String reply) {
        String[] part = reply.split("\t", 4);
        if (part[0].equals("V")) { card.show("Starting", "WhatsApp voice message", true); ask("voice"); return; }
        if (part[0].equals("R")) { recorder(command, part[1].equals("1"), Integer.parseInt(part[2])); return; }
        if (part[0].equals("H")) { showApps(); return; }
        if (part[0].equals("N")) { if (apps != null) { apps = null; ask("move 0"); } return; }
        if (apps != null) return;
        if (part[0].equals("T")) { // a text box is open: name of the box, then what is in it
            if (speller != null) return;
            field = part[1];
            original = new String(Base64.getDecoder().decode(part[2]), StandardCharsets.UTF_8);
            Words words = Typing.words(c);
            speller = new Speller(field.toLowerCase(java.util.Locale.ROOT).contains("search") ? words::order : words.reply(""), original, "close keyboard");
            checked = SystemClock.elapsedRealtime();
            write(true);
            return;
        }
        if (part[0].equals("E")) { // a search was entered: show what it found
            if (speller != null) Typing.sent(c, speller.text());
            speller = null;
            ask("move 0");
            return;
        }
        if (part[0].equals("K")) { // typed, or still typing; may carry Gboard's suggestions
            if (speller != null && command.startsWith("set ") && reply.length() > 2
                    && speller.hint(new String(Base64.getDecoder().decode(command.substring(4)), StandardCharsets.UTF_8),
                    reply.substring(2).split("\t"))) write(true);
            return;
        }
        if (speller != null && !command.equals("send")) { // the box is gone
            speller = null;
            if (command.equals("check")) { ask("move 0"); return; }
        }
        if (speller != null && command.equals("send")) {
            if (part[2].equals("Sent") || part[2].equals("Entered")) {
                Typing.sent(c, speller.text());
                speller.clear();
            } else if (part[2].equals("Keyboard")) speller = null;
            else speller.typed = false; // the text stays in the box, and holding again exits
        }
        boolean item = !part[0].equals("0");
        String place = item ? part[0] + "/" + part[1] : "", label = part[3];
        if (label.length() <= SHORT && !(part[2].isEmpty() && !item))
            card.show(item ? label : part[2] + ": " + label, item ? place + " · " + part[2] : "Turn to pick the next one", !item);
        else // long names go in the description, which holds twice as much
            card.show(item ? place + " · " + part[2] : part[2].isEmpty() ? "Scroll mode" : part[2], label, !item);
    }

    @Override public void taken() { screen.taken(); }

    @Override public void close(boolean again) {
        if (call != null) { call.stop(); call = null; }
        main.removeCallbacksAndMessages(null);
        card.close("Scroll mode OFF", WatchCard.bye(again));
        closed = true;
        screen.release();
        boolean goHome = apps == null && usable();
        io.execute(() -> { screen.leave(goHome); helper.close(); });
        io.shutdown();
    }
}
