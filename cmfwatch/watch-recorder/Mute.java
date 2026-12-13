package dev.local.watchrecorder;

/** The CMF silences its uplink locally, without a Telecom mute event.
 * Ignore short digital dropouts. Never gate quiet nonzero speech. */
public final class Mute {
    private int silentBytes;

    public boolean paused() { return silentBytes >= 16000 * 2 / 4; }

    public boolean accept(byte[] b, int n) {
        for (int i = 0; i < n; i++) if (b[i] != 0) {
            silentBytes = 0;
            return true;
        }
        if (!paused()) silentBytes += n;
        return !paused();
    }
}
