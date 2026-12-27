package dev.local.macros;

import android.content.Context;
import android.media.AudioManager;
import android.os.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Dial 661: turn to pick one of your playlists, click plays it on your earbuds, or on the watch without them. Then turning is the volume, click pauses and goes
 * on, a double click goes back to the lists. Hold exits and leaves the music alone. Starting a list opens it in Spotify for a few seconds
 * (PlaylistOpener); with the phone's screen off that happens in black.
 */
final class SpotifyMode implements WatchMode {
    private static final long AWAKE = 30 * 60000L;
    private final Context c;
    private final WatchCard card;
    private final Speaker speaker;
    private final Crown crown;
    private final AudioManager audio;
    private final PowerManager.WakeLock awake;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable toggle = this::toggle;
    private List<Playlists.Item> lists = new ArrayList<>();
    private int at;
    private Playlists.Item now; // playing or paused; null while you pick
    private long began;
    private boolean closed, loaded, starting;
    private Screen screen; // only while a list is being started

    SpotifyMode(Context c, String channel, Crown crown) {
        this.c = c;
        this.crown = crown;
        audio = c.getSystemService(AudioManager.class);
        awake = c.getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tapmacros:spotify");
        awake.setReferenceCounted(false);
        awake.acquire(AWAKE);
        card = new WatchCard(c, channel, "Spotify mode ON", "Turn to pick a playlist · click plays · hold exits");
        speaker = new Speaker(c, card);
        new Thread(() -> {
            List<Playlists.Item> all = Playlists.load(c);
            main.post(() -> { if (closed) return; loaded = true; lists = all; at = 0; pick(false); });
        }, "playlists").start();
    }

    private void pick(boolean fast) {
        if (lists.isEmpty()) card.show(loaded ? "No playlists" : "Loading playlists", loaded ? "Open one in Spotify first, then dial 661 again" : "One moment", fast);
        else card.show(lists.get(at).name, (at + 1) + "/" + lists.size() + " · click plays · hold exits", fast);
    }

    /** During a phone call the crown is the watch's own. */
    private boolean resting() {
        int m = audio.getMode();
        awake.acquire(AWAKE);
        return closed || starting || speaker.waiting() || m == AudioManager.MODE_RINGTONE || m == AudioManager.MODE_IN_CALL;
    }

    @Override public void turn(int step) {
        if (resting()) return;
        if (now == null) {
            if (!lists.isEmpty()) at = Math.floorMod(at + step, lists.size());
            pick(false);
            return;
        }
        int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        int v = Math.max(0, Math.min(max, audio.getStreamVolume(AudioManager.STREAM_MUSIC) + step));
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0);
        card.show("Volume " + v + "/" + max, now.name + " · click pauses · 2 clicks: lists", false);
    }

    @Override public void click(int count) {
        if (resting()) return;
        if (now == null) { if (count == 1 && !lists.isEmpty()) play(lists.get(at)); return; }
        if (SystemClock.elapsedRealtime() - began < 800) return; // the click that started it, twice
        main.removeCallbacks(toggle);
        if (count == 1) main.postDelayed(toggle, crown.settles(SystemClock.elapsedRealtime()));
        else if (count == 2) { now = null; pick(true); }
    }

    private void play(Playlists.Item p) {
        MusicBridge.hold(); // whatever plays now would go on during the wait
        speaker.need("to play " + p.name, () -> start(p), () -> pick(true));
    }

    private void start(Playlists.Item p) {
        starting = true;
        card.show("Starting", p.name + " · one moment", true);
        Screen s = screen = new Screen(c);
        new Thread(() -> {
            String said = "";
            try {
                if (!s.prepare()) said = "locked";
                else for (String line : AdbShell.run("CLASSPATH=" + c.getApplicationInfo().sourceDir + " app_process /system/bin dev.local.macros.PlaylistOpener " + p.uri).split("\n"))
                    if (line.startsWith("opener ")) said = line.substring(7).trim();
                for (int i = 0; i < 40 && !said.equals("locked") && !MusicBridge.playing(); i++) Thread.sleep(100);
            } catch (Exception e) { android.util.Log.w("SpotifyMode", e); }
            android.util.Log.w("SpotifyMode", said.split(" ")[0] + ", playing " + MusicBridge.playing());
            String result = said;
            main.post(() -> started(p, result));
            // Back to the app you were in.
            boolean home = true;
            String[] part = said.split(" ");
            android.content.Intent back = part.length < 2 || part[1].equals("com.spotify.music") ? null : c.getPackageManager().getLaunchIntentForPackage(part[1]);
            if (back != null && back.getComponent() != null) try {
                AdbShell.run(Root.launchCommand(back.getComponent().getPackageName(), back.getComponent().getClassName(), false) + " >/dev/null 2>&1; sleep 0.4");
                home = false;
            } catch (Exception e) { android.util.Log.w("SpotifyMode", e); }
            if (!said.equals("locked")) s.leave(home); else s.leave(false);
            new Handler(Looper.getMainLooper()).post(s::release);
        }, "playlist").start();
    }

    private void started(Playlists.Item p, String said) {
        screen = null;
        starting = false;
        if (closed) return;
        began = SystemClock.elapsedRealtime();
        if (said.equals("locked")) { card.show("Phone stayed locked", LockWidget.skipping(c) ? "Click to try again" : "Set your lock widget to OFF, then click again", true); return; }
        if (!MusicBridge.playing()) { card.show("Did not start", p.name + " · click tries again", true); return; }
        now = p;
        int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        if (!speaker.headphones() && audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) audio.setStreamVolume(AudioManager.STREAM_MUSIC, max / 3, 0);
        card.show("Playing", p.name + " · turn: volume · click pauses", true);
    }

    private void toggle() {
        if (resting() || now == null) return;
        if (MusicBridge.playing()) {
            MusicBridge.hold();
            card.show("Paused", now.name + " · click goes on · 2 clicks: lists", true);
            return;
        }
        speaker.need("to go on", () -> main.postDelayed(() -> {
            if (closed || now == null) return;
            MusicBridge.goOn();
            card.show("Playing", now.name + " · turn: volume · click pauses", true);
        }, 300), () -> card.show("Paused", now.name + " · click goes on", true));
    }

    @Override public void taken() { if (screen != null) screen.taken(); }

    @Override public boolean hold() { return !starting && !speaker.waiting(); }

    @Override public void close(boolean again) {
        closed = true;
        main.removeCallbacksAndMessages(null);
        card.close("Spotify mode OFF", WatchCard.bye(again));
        speaker.close();
        if (awake.isHeld()) awake.release();
    }
}
