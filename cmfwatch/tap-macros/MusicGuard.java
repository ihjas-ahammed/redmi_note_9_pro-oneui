package dev.local.macros;

import android.content.Context;
import android.media.*;
import android.os.*;
import android.util.Log;
import java.util.List;

/**
 * In 66: when something starts to play out loud, without earbuds and without the watch's speaker, it is paused at once, Assistant is asked for,
 * and then it goes on from where it began, so nothing is missed. Main thread only.
 */
final class MusicGuard {
    private final Speaker speaker;
    private final WatchCard card;
    private final AudioManager audio;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final AudioFocusRequest focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            .setOnAudioFocusChangeListener(x -> {}).build();
    private final java.util.function.BooleanSupplier busy;
    private boolean on, closed, focused;

    private final AudioManager.AudioPlaybackCallback sound = new AudioManager.AudioPlaybackCallback() {
        @Override public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> all) { look.run(); }
    };

    /**
     * A player alone is not sound: WhatsApp starts silent ones (clips without audio) while you scroll. So it only counts once music audio
     * really runs, which is looked at again shortly for as long as such a player is there.
     */
    private final Runnable look = new Runnable() {
        @Override public void run() {
            main.removeCallbacks(this);
            boolean player = playing(audio.getActivePlaybackConfigurations()), now = player && audio.isMusicActive();
            boolean began = now && !on;
            on = now;
            if (began) began();
            else if (player && !now) main.postDelayed(this, 60);
        }
    };

    /** busy: a recording is going on, which plays no music of its own. */
    MusicGuard(Context c, Speaker speaker, WatchCard card, java.util.function.BooleanSupplier busy) {
        this.speaker = speaker;
        this.card = card;
        this.busy = busy;
        audio = c.getSystemService(AudioManager.class);
        audio.registerAudioPlaybackCallback(sound, main);
        look.run(); // may be playing out loud already
    }

    private static boolean playing(List<AudioPlaybackConfiguration> all) {
        for (AudioPlaybackConfiguration p : all) {
            AudioAttributes a = p.getAudioAttributes();
            int use = a.getUsage();
            if ((use == AudioAttributes.USAGE_MEDIA || use == AudioAttributes.USAGE_GAME || use == AudioAttributes.USAGE_UNKNOWN)
                    && a.getContentType() != AudioAttributes.CONTENT_TYPE_SONIFICATION) return true;
        }
        return false;
    }

    private void began() {
        if (closed || busy.getAsBoolean() || speaker.waiting() || speaker.headphones() || speaker.open()) return;
        hold(0);
    }

    /** The player's own state can come a moment after its sound. */
    private void hold(int tries) {
        if (closed || speaker.open()) return;
        Runnable goOn = MusicBridge.hold();
        if (goOn == null && tries < 3) { main.postDelayed(() -> hold(tries + 1), 120); return; }
        if (goOn == null) { // a player without controls, such as a voice message: ask it to make way
            focused = audio.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
            goOn = this::unfocus;
        }
        Log.w("MusicGuard", focused ? "held by focus" : "held");
        Runnable then = goOn;
        speaker.need("to hear it there, it waits for you", () -> main.postDelayed(then, 500), () -> card.show("Paused", "Assistant was not pressed. Play again to retry", true));
    }

    private void unfocus() { if (focused) { focused = false; audio.abandonAudioFocusRequest(focus); } }

    void close() {
        closed = true;
        audio.unregisterAudioPlaybackCallback(sound);
        main.removeCallbacksAndMessages(null);
        unfocus();
    }
}
