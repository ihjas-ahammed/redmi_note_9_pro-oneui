package dev.local.macros;

/** Without any Android: which play on the phone's own speaker has to be asked about first. */
final class SpeakerCheck {
    /** A pause up to this long does not ask again. */
    static final long SAME = 2 * 60000L;
    private boolean playing, allowed;
    private long stopped;

    /** Music plays; aloud = on the phone's own speaker, loud enough to be heard. True: pause it and ask. */
    boolean playing(boolean aloud, long now) {
        boolean was = playing;
        playing = true;
        if (!aloud) { allowed = false; return false; }
        if (was || allowed && now - stopped <= SAME) return false;
        allowed = false;
        return true;
    }

    void stopped(long now) {
        if (playing) stopped = now;
        playing = false;
    }

    /** The answer was yes. */
    void allow(long now) {
        allowed = true;
        stopped = now;
    }
}
