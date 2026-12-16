package dev.local.macros;

import java.util.Properties;
import java.util.concurrent.ArrayBlockingQueue;

/** A script is a .meta with links to recordings. Never launch a nested script. */
final class WatchScript {
    static final String RECORDER = "recorder";
    static final String PLAYBACK = "watchplay";

    static int playbackSlot(Properties m) {
        String code = m.getProperty("number", "");
        return "1".equals(m.getProperty(PLAYBACK)) && code.matches("45[0-9]") ? code.charAt(2) - '0' : -1;
    }

    static boolean backgroundRecorder(Properties m) {
        return playbackSlot(m) < 0 && (Miles.voice(m) || (isScript(m) && "1".equals(m.getProperty(RECORDER))));
    }

    static String launchCommand(boolean recorder, int slot, boolean voice) {
        if (slot < 0 && (recorder || voice))
            return "am start-foreground-service --user 0 -n " + (recorder
                    ? "dev.local.watchrecorder/.Recording" : "dev.local.macros/.MilesAudio");
        String activity = slot >= 0 ? "dev.local.watchrecorder/.Playback" : "dev.local.macros/.LinkStart";
        return "am start -W -f 0x10008000 -n " + activity;
    }

    static final String KIND = "script";
    static final String LINK_VOLUME = "linkvolume";
    enum Action {
        START("Start call"), UP("Volume up"), DOWN("Volume down"), MUTE("Mute"),
        UNMUTE("Unmute"), END("End call");

        final String label, key;
        Action(String label) {
            this.label = label;
            key = "on." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    static boolean isScript(Properties p) { return "1".equals(p.getProperty(KIND)); }

    static String recording(Properties p, Action a) {
        return p.getProperty(a.key, "");
    }

    static boolean uses(Properties p, String name) {
        for (Action a : Action.values()) if (name.equals(recording(p, a))) return true;
        return false;
    }

    static boolean validCode(String code) {
        return code.matches("[0-9]{1,8}") && !code.matches("[1-6]") && !code.startsWith("00");
    }

    // One producer (the audio monitor) and one consumer (the touch injector).
    // A slider jump is one action. Never accumulate a long backlog of stale taps.
    private final ArrayBlockingQueue<Action> pending = new ArrayBlockingQueue<>(8);
    private final boolean linkVolume;
    private boolean initialized, muted;
    private int voice, sco, media;
    private volatile boolean armed, ended;
    private volatile long muteQuietUntil;

    WatchScript(Properties settings) {
        linkVolume = "1".equals(settings.getProperty(LINK_VOLUME));
    }

    void arm() { armed = true; }

    // Only mirror a change if Android hasn't already moved the media slider.
    int sample(int voice, int sco, boolean muted, int media) {
        if (!armed || ended) return 0;
        int direction = 0;
        if (initialized) {
            if (sco >= 0 && this.sco >= 0) direction = Integer.compare(sco, this.sco);
            if (direction == 0) direction = Integer.compare(voice, this.voice);
            if (direction != 0) pending.offer(direction > 0 ? Action.UP : Action.DOWN);
            if (muted != this.muted && System.nanoTime() >= muteQuietUntil)
                pending.offer(muted ? Action.MUTE : Action.UNMUTE);
        }
        int adjust = linkVolume && media == this.media ? direction : 0;
        initialized = true;
        this.voice = voice;
        this.sco = sco;
        this.muted = muted;
        this.media = media;
        return adjust;
    }

    // A tap on an in-app mute toggle can itself change Android's mic state.
    // Sample the new baseline without starting a loop of opposing taps.
    void muteTap(boolean playing) {
        muteQuietUntil = playing ? Long.MAX_VALUE : System.nanoTime() + 300_000_000L;
    }

    void end() {
        if (ended) return;
        ended = true;
        pending.clear();
    }

    boolean ended() { return ended; }
    Action take() throws InterruptedException { return pending.take(); }
    Action poll() { return pending.poll(); }
}
