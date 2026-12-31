package dev.local.macros;

import android.app.*;
import android.content.*;
import android.os.*;
import android.service.notification.StatusBarNotification;
import android.util.Log;
import java.util.ArrayList;
import java.util.List;

/**
 * Dial 33: pick a notification that can be answered and write the reply with the crown. It uses the notification's
 * own reply action, so the phone can stay locked with its screen off, and nothing here needs the internet.
 */
final class ReplyMode implements WatchMode {
    private static final long IDLE = 5 * 60000L;

    private static final class Item {
        String key, from, app, text;
        PendingIntent send;
        RemoteInput[] inputs;
    }

    private final Context c;
    private final WatchCard card;
    private final Screen screen;
    private final Runnable end;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable idle;
    private final PowerManager.WakeLock awake;
    private List<Item> items = new ArrayList<>();
    private int at;
    private Item open;      // the one being answered
    private volatile Speller speller;

    ReplyMode(Context c, String channel, Runnable end) {
        this.c = c;
        this.end = end;
        idle = end;
        awake = c.getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tapmacros:reply");
        awake.setReferenceCounted(false);
        card = new WatchCard(c, channel, "Reply mode ON", "Turn to pick · click to write · hold or dial 33 to exit");
        screen = new Screen(c);
        touched();
        new Thread(() -> Typing.prepare(c), "words").start();
        load(null);
        list(false);
    }

    private void touched() {
        main.removeCallbacks(idle);
        main.postDelayed(idle, IDLE);
        awake.acquire(IDLE + 5000);
    }

    /** Newest first, keeping the picked one picked. */
    private void load(String keep) {
        items = new ArrayList<>();
        StatusBarNotification[] all = MusicBridge.current();
        java.util.Arrays.sort(all, (a, b) -> Long.compare(b.getPostTime(), a.getPostTime()));
        for (StatusBarNotification s : all) {
            Notification n = s.getNotification();
            boolean ours = s.getPackageName().equals(c.getPackageName()) && !Notify.TEST_CHANNEL.equals(n.getChannelId());
            if (ours || n.actions == null || (n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) continue;
            for (Notification.Action a : n.actions) {
                if (a.actionIntent == null || a.getRemoteInputs() == null) continue;
                boolean free = false;
                for (RemoteInput r : a.getRemoteInputs()) free |= r.getAllowFreeFormInput();
                if (!free) continue;
                Item it = new Item();
                it.key = s.getKey();
                it.from = text(n, Notification.EXTRA_TITLE);
                it.text = text(n, Notification.EXTRA_TEXT);
                it.send = a.actionIntent;
                it.inputs = a.getRemoteInputs();
                try { it.app = String.valueOf(c.getPackageManager().getApplicationLabel(c.getPackageManager().getApplicationInfo(s.getPackageName(), 0))); }
                catch (Exception e) { it.app = ""; }
                if (it.from.isEmpty()) it.from = it.app;
                items.add(it);
                break;
            }
        }
        at = Math.max(0, Math.min(at, items.size() - 1));
        for (int i = 0; i < items.size(); i++) if (items.get(i).key.equals(keep)) at = i;
    }

    private static String text(Notification n, String key) {
        CharSequence s = n.extras.getCharSequence(key);
        return s == null ? "" : s.toString().replaceAll("\\s+", " ").trim();
    }

    private void list(boolean now) {
        if (items.isEmpty()) { card.show("Nothing to answer", "No notification with a reply button. Hold or dial 33 to exit.", now); return; }
        Item it = items.get(at);
        String place = (at + 1) + "/" + items.size() + (it.app.isEmpty() || it.app.equals(it.from) ? "" : " · " + it.app);
        card.show(it.from, place + (it.text.isEmpty() ? "" : " · " + it.text), now);
    }

    private void write(boolean now) { card.show(speller.title("To " + open.from), speller.help("To " + open.from, "hold sends"), now); }

    @Override public void turn(int steps) {
        touched();
        if (speller != null) { if (speller.turn(steps)) write(false); return; }
        String keep = items.isEmpty() ? null : items.get(at).key;
        load(keep);
        if (!items.isEmpty()) at = Math.floorMod(at + steps, items.size());
        list(false);
    }

    @Override public boolean typing() { return speller != null; }
    @Override public void dial(String digits) {
        touched();
        if (speller.dial(digits) == Speller.Did.SEND && !speller.text().trim().isEmpty()) send(); else write(true);
    }

    @Override public void click(int count) {
        touched();
        if (speller != null && count == 2) {
            if (speller.back()) write(true); else { back(); list(true); } // nothing to erase: back to the list
            return;
        }
        if (speller != null && count == 3) { back(); list(true); return; } // cancelled
        if (count > 1) return;
        if (speller == null) {
            if (items.isEmpty()) { load(null); list(true); return; }
            open = items.get(at);
            speller = new Speller(Typing.words(c).reply(open.text), "", "back to list");
            write(true);
            return;
        }
        switch (speller.click()) {
            case SEND: if (speller.text().trim().isEmpty()) write(true); else send(); break;
            case LEAVE: back(); list(true); break;
            case NOTHING: break;
            default: write(true);
        }
    }

    @Override public void notDouble() { if (speller != null) speller.restore(); }

    /** Holding sends what is written. With nothing written it goes back to the list, and from the list it exits. */
    @Override public boolean hold() {
        touched();
        if (speller == null) return true;
        if (speller.text().trim().isEmpty()) { back(); list(true); } else send();
        return false;
    }

    private void back() { speller = null; open = null; load(null); }

    private void send() {
        String text = speller.text().trim(), to = open.from;
        try {
            Intent fill = new Intent();
            Bundle answers = new Bundle();
            for (RemoteInput r : open.inputs) if (r.getAllowFreeFormInput()) answers.putCharSequence(r.getResultKey(), text);
            RemoteInput.addResultsToIntent(open.inputs, fill, answers);
            RemoteInput.setResultsSource(fill, RemoteInput.SOURCE_FREE_FORM_INPUT);
            open.send.send(c, 0, fill);
        } catch (PendingIntent.CanceledException e) {
            card.show("Not sent", to + "'s notification is gone. Your text is still here.", true);
            return;
        } catch (RuntimeException e) {
            Log.w("ReplyMode", e);
            card.show("Not sent", "The app refused the reply. Your text is still here.", true);
            return;
        }
        Typing.sent(c, text);
        back();
        card.show("Sent to " + to, text, true);
    }

    @Override public void taken() { screen.taken(); }

    @Override public void close(boolean again) {
        main.removeCallbacks(idle);
        card.close("Reply mode OFF", WatchCard.bye(again));
        if (awake.isHeld()) awake.release();
        screen.release();
        new Thread(() -> screen.leave(false), "screen").start();
    }
}
