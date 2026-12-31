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
 * types instead. Dial 662 begins in WhatsApp and 6621 in its search; there a dial of 1 goes to the search, to the message
 * box, or to what can be done with the message you clicked. ScreenCursor does the reading and pressing as root; this side keeps the state and the watch card.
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
    private volatile Speller speller; // non-null while typing; main thread only
    private String field = "", original = "";
    private long checked;
    private java.util.List<Apps.App> apps; // non-null on the home screen or with the screen off
    private int app;
    private final boolean stay; // test only: keep the app list whatever is on the screen
    private volatile boolean closed;
    private boolean loading, awakeNow;
    private final Crown crown;
    private final Speaker speaker;
    private final MusicGuard guard;
    private final Runnable single = () -> {
        if (closed || speller != null || apps != null) return;
        ask("click");
        main.postDelayed(() -> { if (!closed && !busy() && speller == null && apps == null) ask("rec"); }, 1000);
    };

    ScrollMode(Context c, String channel, boolean stay, Crown crown, String go) {
        this.crown = crown;
        this.c = c;
        this.stay = stay;
        screen = new Screen(c);
        helper = new HelperLink(c, ScreenCursor.class, ScreenCursor.SOCKET, Apps.home(c));
        card = new WatchCard(c, channel, "Scroll mode ON", "Turn to pick · click opens · hold or dial 66 to exit");
        speaker = new Speaker(c, card);
        Lines.load(c);
        guard = new MusicGuard(c, speaker, card, this::busy);
        awakeNow = usable();
        new Thread(() -> Typing.prepare(c), "words").start();
        if (go != null) go(go); else if (stay || !awakeNow) showApps(); else ask("move 0");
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

    /** Dial 662, 6621 or 663: WhatsApp's list of chats, its search, or the sessions in Claude. */
    void go(String where) {
        if (busy()) return;
        boolean search = where.equals("search");
        String name = where.equals("claude") ? "Claude" : "WhatsApp";
        speller = null;
        card.show("Opening " + name, search ? "Search" : name.equals("Claude") ? "Sessions" : "Chats", true);
        io.execute(() -> {
            try {
                if (!screen.prepare()) {
                    main.post(() -> { if (!closed) card.show("Lock screen stayed on", LockWidget.skipping(c) ? "Dial again to retry" : "Set your lock widget to OFF, then dial again", true); });
                    return;
                }
                main.post(() -> { if (!closed) { apps = null; ask(search ? "find" : name.equals("Claude") ? "sessions" : "chats"); } });
            } catch (Exception e) {
                Log.w("ScrollMode", e);
                main.post(() -> { if (!closed) card.show("Not opened", name, true); });
            }
        });
    }

    // ---- sound and recording. Assistant on the watch opens its speaker and microphone for the whole mode, never through a call.

    private String to;                 // WhatsApp: the chat a voice message is being made for, else null
    private int note = VoiceNote.WAIT;
    private boolean recording, paused; // another app records by itself; this only presses its buttons
    private boolean watchMic;
    private boolean explore, noStop;   // the crown picks buttons as usual while the app records: you turned it, or none was found
    private int quiet;
    private final Runnable poll = this::poll;
    private final Runnable toggle = () -> { if (closed) return; if (to != null) mute(); else if (recording) pause(!paused); };

    private boolean busy() { return to != null || recording; }

    private void startNote(String chat) {
        to = chat;
        note = VoiceNote.WAIT;
        speaker.needMic("then talk · for " + chat, () -> io.execute(() -> {
            try { VoiceNote.begin(c, this::note); }
            catch (Exception e) { Log.w("ScrollMode", e); main.post(() -> { if (!closed) endNote("Not recording", "Could not start the recorder"); }); }
        }), () -> endNote("Not recording", "Assistant was not pressed"));
    }

    private static String clock(long ms) { return ms / 60000 + ":" + String.format(java.util.Locale.ROOT, "%02d", ms / 1000 % 60); }

    private void note(int state, long ms, String detail) {
        if (closed || to == null) return;
        note = state;
        switch (state) {
            case VoiceNote.TALK: card.show("Listening", "Click mutes · hold sends to " + to, true); break;
            case VoiceNote.MUTE: card.show("Muted · " + clock(ms), "Click goes on · hold sends to " + to, true); break;
            case VoiceNote.LOST: card.show("Paused · " + clock(ms), (speaker.headphones() ? "Earbuds mic is gone" : "Press Assistant to go on") + " · hold sends to " + to, true); break;
            case VoiceNote.SAVED:
                speaker.micDone();
                card.show("Sending · " + clock(ms), to, true);
                ask("note " + detail + " " + Base64.getEncoder().encodeToString(to.getBytes(StandardCharsets.UTF_8)));
                break;
            case VoiceNote.FAILED: endNote(detail.isEmpty() ? "Cancelled" : "Not sent", detail.isEmpty() ? "Nothing was sent" : detail); break;
            default:
        }
    }

    private void endNote(String title, String text) {
        to = null;
        speaker.micDone();
        card.show(title, text, true);
    }

    private void mute() {
        if (note != VoiceNote.TALK && note != VoiceNote.MUTE) return;
        VoiceNote.mute(!VoiceNote.muted());
    }

    /** Some other app began to record. It pauses until the watch's microphone is open, if it has a pause button. */
    private void startOther() {
        recording = true;
        paused = explore = noStop = false;
        watchMic = speaker.open();
        quiet = 0;
        if (watchMic) { other(); main.postDelayed(poll, 1000); return; }
        paused = true;
        ask("pause");
        Runnable goOn = () -> {
            if (!recording) return;
            watchMic = speaker.open();
            if (!explore) pause(false);
            other();
            main.postDelayed(poll, 1000);
        };
        speaker.needMic("to record with its mic", () -> main.postDelayed(goOn, 300), goOn);
    }

    private void other() {
        card.show(paused ? "Paused" : watchMic ? Speaker.earMic() ? "Recording · earbuds mic" : "Recording · watch mic" : "Recording · phone mic",
                (paused ? "Click goes on" : "Click pauses") + " · hold finishes" + (watchMic ? "" : " · Assistant opens the watch mic"), true);
    }

    private void poll() {
        if (closed || !recording) return;
        boolean now = speaker.open();
        if (now != watchMic) { watchMic = now; if (!explore) other(); }
        ask("rec");
        main.postDelayed(poll, 1000);
    }

    private void pause(boolean on) {
        paused = on;
        quiet = 0;
        ask(on ? "pause" : "resume");
    }

    /** Tells what pressing pause, resume or stop came to. When there is no such button you look for it yourself. */
    private void pressed(String command, String result) {
        if (command.equals("end")) {
            if (result.equals("Still recording")) { explore = noStop = true; return; }
            recording = false;
            speaker.micDone();
            main.removeCallbacks(poll);
        } else if (result.startsWith("No ")) { paused = false; explore = true; }
    }

    private void recorder(boolean on) {
        if (to != null) return;
        if (!recording) { if (on) startOther(); return; } // a button just pressed began a recording
        quiet = on || paused ? 0 : quiet + 1;
        if (quiet < 3) return;
        recording = false; // finished on the phone, or paused with a button you picked: then the watch mic stays open
        main.removeCallbacks(poll);
        if (explore) return;
        speaker.micDone();
        ask("move 0");
    }

    private Pages reading; // the latest output of a Claude session, while it is read
    private final Pages.Pace paced = new Pages.Pace();

    private void page(boolean now) { card.show(reading.below() <= 0 ? "Latest output · end" : reading.top == 0 ? "Latest output" : "Latest output · " + Math.max(1, reading.top * 100 / (reading.top + Pages.SHOWN + reading.below())) + "%", reading.text(), now); }
    private void leave() { reading = null; ask("move 0"); }

    /** Turns that arrive while the helper is busy are added up, so a fast spin never queues. */
    @Override public void turn(int step) {
        if (speaker.waiting()) return;
        if (to != null) return;
        if (reading != null) {
            if (paced.turn(step > 0, SystemClock.elapsedRealtime()) && reading.move(step > 0) != 0) page(true);
            return;
        }
        if (recording) { main.removeCallbacks(toggle); explore = true; }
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
            if (speller.turn(step)) {
                write(false);
                if (speller.dialled) { main.removeCallbacks(put); main.postDelayed(put, 400); }
            }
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

    @Override public boolean typing() { return speller != null; }
    @Override public boolean writing() { Speller s = speller; return s != null && !s.sent; }
    @Override public boolean one() { return !closed && speller == null && apps == null && !busy(); }
    @Override public void dial(String digits) {
        if (speller == null) { reading = null; if (!speaker.waiting()) ask("one"); return; }
        boolean send = speller.dial(digits) == Speller.Did.SEND;
        put();
        if (send && !speller.text().trim().isEmpty()) send(); else write(true);
    }

    @Override public void click(int count) {
        if (speaker.waiting()) return;
        if (to != null || recording && !explore) { // a triple click throws a voice message away
            main.removeCallbacks(toggle);
            if (count == 1) main.postDelayed(toggle, crown.settles(SystemClock.elapsedRealtime()));
            else if (count == 3 && to != null) VoiceNote.finish(false);
            return;
        }
        if (reading != null) { if (count == 2) leave(); return; }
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
            case NOTHING: break;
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
        if (speaker.waiting()) return false;
        if (to != null) {
            if (note < VoiceNote.SAVED) VoiceNote.finish(note != VoiceNote.WAIT); // nothing was said yet: cancel
            return false;
        }
        if (reading != null) { leave(); return false; }
        if (recording && speller == null && !noStop) { ask("end"); return false; } // if that found no stop button, holding again exits
        if (apps != null) { if (!apps.isEmpty()) open(apps.get(app)); return false; }
        if (speller == null || !speller.typed || speller.text().trim().isEmpty()) return true;
        send();
        return false;
    }

    private void write(boolean now) { card.show(speller.title(field), speller.help(field, "hold sends"), now); }

    private final Runnable put = () -> { if (!closed && speller != null) put(); }; // after a turn that picked another word
    private void put() {
        main.removeCallbacks(put);
        ask("set " + Base64.getEncoder().encodeToString(speller.text().getBytes(StandardCharsets.UTF_8)));
    }

    private void send() {
        if (main.hasCallbacks(put)) put();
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
            main.post(() -> {
                if (closed) return;
                speller = null;
                if (command.startsWith("note ")) { to = null; card.show("Maybe not sent", "Look in WhatsApp", true); return; }
                card.show("Scroll mode problem", "Could not read the screen. Try again.", true);
            });
        }
    }

    private void handle(String command, String reply) {
        String[] part = reply.split("\t", 4);
        if (part[0].equals("V")) {
            String chat = new String(Base64.getDecoder().decode(part[1]), StandardCharsets.UTF_8);
            if (chat.isEmpty()) card.show("Not recording", "Could not read whose chat this is", true); else startNote(chat);
            return;
        }
        if (command.startsWith("note ")) { to = null; card.show(part[2], part[3], true); return; }
        if (part[0].equals("R")) { recorder(part[1].equals("1")); return; }
        if (recording && part[0].equals("0") && command.matches("pause|resume|end")) pressed(command, part[2]);
        if (part[0].equals("P")) { // a long text, to read in cards
            reading = new Pages(new String(Base64.getDecoder().decode(part[1]), StandardCharsets.UTF_8), 0);
            page(true);
            return;
        }
        reading = null;
        if (part[0].equals("H")) { showApps(); return; }
        if (part[0].equals("N")) { if (apps != null) { apps = null; ask("move 0"); } return; }
        if (apps != null) return;
        if (part[0].equals("T")) { // a text box is open: name of the box, then what is in it
            if (speller != null) return;
            field = part[1];
            original = new String(Base64.getDecoder().decode(part[2]), StandardCharsets.UTF_8);
            Words words = Typing.words(c);
            speller = new Speller(field.toLowerCase(java.util.Locale.ROOT).contains("search") ? words::order : words.reply(""), original, "close keyboard", part.length > 3 && part[3].equals("numbers"));
            checked = SystemClock.elapsedRealtime();
            write(true);
            return;
        }
        if (part[0].equals("E")) { // a search was entered: show what it found
            if (speller != null && !speller.numbers) Typing.sent(c, speller.text());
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
                if (!speller.numbers) Typing.sent(c, speller.text()); // may be a code or an amount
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
        if (to != null && note < VoiceNote.SAVED) VoiceNote.drop();
        guard.close();
        speaker.close();
        main.removeCallbacksAndMessages(null);
        card.close("Scroll mode OFF", WatchCard.bye(again));
        closed = true;
        screen.release();
        boolean goHome = apps == null && usable();
        io.execute(() -> { screen.leave(goHome); helper.close(); });
        io.shutdown();
    }
}
