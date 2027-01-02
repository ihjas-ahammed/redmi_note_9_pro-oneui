package dev.local.macros;

import android.content.*;
import android.media.*;
import android.media.session.*;
import android.os.*;
import android.service.notification.NotificationListenerService;
import android.util.Log;
import android.view.KeyEvent;
import java.util.List;

/**
 * A stand-in media session between the watch (Miles) and Spotify. Miles drives whichever session is
 * first, so this one mirrors Spotify and stays in front while nothing else plays. A play that comes
 * from the watch gets the volume rule: silent without headphones, at least half with them.
 * It is a NotificationListenerService only because reading other sessions needs that access.
 */
public final class MusicBridge extends NotificationListenerService {
    private static final String SPOTIFY = "com.spotify.music", WATCH = "ai.meta.miles", TAG = "MusicBridge";
    private static final long ACTIONS = PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
            | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SKIP_TO_NEXT
            | PlaybackState.ACTION_SKIP_TO_PREVIOUS | PlaybackState.ACTION_STOP;
    private final Handler main = new Handler(Looper.getMainLooper());
    private MediaSession session;
    private MediaSessionManager manager;
    private MediaController spotify;
    private long lastBump;
    private final SpeakerCheck speaker = new SpeakerCheck();

    private final MediaController.Callback mirror = new MediaController.Callback() {
        @Override public void onMetadataChanged(MediaMetadata m) { publish(); }
        @Override public void onPlaybackStateChanged(PlaybackState s) { speakerCheck(); publish(); front(); }
        @Override public void onSessionDestroyed() { follow(null); publish(); }
    };
    private final MediaSessionManager.OnActiveSessionsChangedListener changed = list -> { find(list); front(); };

    /**
     * Hides the call screen for watch shortcuts again after a reboot. This service is started by Android at boot.
     * The script (phone-fixes/shortcut-ui) checks everything itself and does nothing if the filter is on already.
     */
    private void hideShortcutCalls() {
        new Thread(() -> {
            for (int i = 0; i < 12; i++) {
                try {
                    AdbShell.run("[ -f /data/adb/cmf-ui/run.sh ] && [ \"$(getprop sys.boot_completed)\" = 1 ] && "
                            + "{ setsid nohup sh /data/adb/cmf-ui/run.sh >/data/local/tmp/cmf-ui.log 2>&1 </dev/null & sleep 1; }");
                    Log.w(TAG, "call screen filter started");
                    return;
                } catch (Exception e) { SystemClock.sleep(10000); }
            }
            Log.w(TAG, "call screen filter not started");
        }, "filter").start();
    }

    private static volatile MusicBridge live;

    /** The notifications on the phone now, for replying from the watch. */
    static android.service.notification.StatusBarNotification[] current() {
        MusicBridge b = live;
        try {
            android.service.notification.StatusBarNotification[] all = b == null ? null : b.getActiveNotifications();
            if (all != null) return all;
        } catch (RuntimeException e) { Log.w(TAG, "notifications: " + e); }
        return new android.service.notification.StatusBarNotification[0];
    }

    /**
     * Pauses everything that plays through a media session. The answer lets it go on from the moment it was paused, or a
     * touch before; null when nothing was playing.
     */
    static Runnable hold() {
        MusicBridge b = live;
        if (b == null || b.manager == null) return null;
        java.util.Map<MediaController, Long> held = new java.util.LinkedHashMap<>();
        for (MediaController c : b.manager.getActiveSessions(new ComponentName(b, MusicBridge.class))) {
            PlaybackState s = c.getPlaybackState();
            if (b.getPackageName().equals(c.getPackageName()) || s == null || s.getState() != PlaybackState.STATE_PLAYING) continue;
            long at = s.getPosition() + (long) ((SystemClock.elapsedRealtime() - s.getLastPositionUpdateTime()) * s.getPlaybackSpeed());
            boolean seek = (s.getActions() & PlaybackState.ACTION_SEEK_TO) != 0;
            // Just begun: from its very start again. Otherwise half a second back.
            held.put(c, !seek ? -1L : at < 4000 ? 0L : at - 500);
            c.getTransportControls().pause();
        }
        if (held.isEmpty()) return null;
        return () -> held.forEach((c, at) -> {
            if (at >= 0) c.getTransportControls().seekTo(at);
            c.getTransportControls().play();
        });
    }

    static boolean playing() {
        MusicBridge b = live;
        PlaybackState s = b == null || b.spotify == null ? null : b.spotify.getPlaybackState();
        return s != null && s.getState() == PlaybackState.STATE_PLAYING;
    }

    static void goOn() {
        MusicBridge b = live;
        if (b != null) { if (b.spotify != null) b.spotify.getTransportControls().play(); else b.wake(); }
    }

    @Override public void onListenerConnected() {
        live = this;
        LockWidget.ensure(this);
        if (session != null) return;
        hideShortcutCalls();
        session = new MediaSession(this, "TapMusic");
        session.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { play(); }
            @Override public void onPause() { if (spotify != null) spotify.getTransportControls().pause(); }
            @Override public void onStop() { onPause(); }
            @Override public void onSkipToNext() { if (spotify != null) spotify.getTransportControls().skipToNext(); }
            @Override public void onSkipToPrevious() { if (spotify != null) spotify.getTransportControls().skipToPrevious(); }
        }, main);
        manager = getSystemService(MediaSessionManager.class);
        ComponentName me = new ComponentName(this, MusicBridge.class);
        manager.addOnActiveSessionsChangedListener(changed, me, main);
        // What plays already when this starts is left alone.
        for (MediaController c : manager.getActiveSessions(me))
            if (SPOTIFY.equals(c.getPackageName()) && isPlaying(c)) speaker.playing(false, SystemClock.elapsedRealtime());
        find(manager.getActiveSessions(me));
        publish();
        session.setActive(true);
        front();
    }

    @Override public void onListenerDisconnected() { release(); }
    @Override public void onDestroy() { release(); super.onDestroy(); }

    private void release() {
        if (live == this) live = null;
        main.removeCallbacksAndMessages(null);
        if (manager != null) manager.removeOnActiveSessionsChangedListener(changed);
        follow(null);
        if (session != null) session.release();
        session = null;
    }

    private void follow(MediaController c) {
        if (spotify != null) spotify.unregisterCallback(mirror);
        spotify = c;
        if (c != null) c.registerCallback(mirror, main);
    }

    private void find(List<MediaController> list) {
        if (list == null || session == null) return;
        for (MediaController c : list) {
            if (!SPOTIFY.equals(c.getPackageName())) continue;
            if (spotify == null || !spotify.getSessionToken().equals(c.getSessionToken())) { follow(c); speakerCheck(); publish(); }
            return;
        }
    }

    private void publish() {
        if (session == null) return;
        SharedPreferences last = getSharedPreferences("music", 0);
        MediaMetadata m = spotify == null ? null : spotify.getMetadata();
        String title = m == null ? null : m.getString(MediaMetadata.METADATA_KEY_TITLE);
        String artist = m == null ? null : m.getString(MediaMetadata.METADATA_KEY_ARTIST);
        if (title != null) last.edit().putString("title", title).putString("artist", artist).apply();
        else { title = last.getString("title", "Spotify"); artist = last.getString("artist", "Tap play"); }
        session.setMetadata(new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, m == null ? 0 : m.getLong(MediaMetadata.METADATA_KEY_DURATION))
                .build());
        session.setPlaybackState(state());
    }

    private PlaybackState state() {
        PlaybackState s = spotify == null ? null : spotify.getPlaybackState();
        return new PlaybackState.Builder().setActions(ACTIONS)
                .setState(s == null ? PlaybackState.STATE_PAUSED : s.getState(), s == null ? 0 : s.getPosition(),
                        s == null ? 0f : s.getPlaybackSpeed(), s == null ? SystemClock.elapsedRealtime() : s.getLastPositionUpdateTime())
                .build();
    }

    /** Move in front of Spotify and of idle players, but never over another app that is playing. */
    private void front() {
        if (session == null) return;
        List<MediaController> list = manager.getActiveSessions(new ComponentName(this, MusicBridge.class));
        if (list.isEmpty() || getPackageName().equals(list.get(0).getPackageName())) return;
        MediaController first = list.get(0);
        PlaybackState s = first.getPlaybackState();
        if (!SPOTIFY.equals(first.getPackageName()) && s != null && s.getState() == PlaybackState.STATE_PLAYING) return;
        long now = SystemClock.elapsedRealtime();
        if (now - lastBump < 1500) return;
        lastBump = now;
        // Android reorders sessions when one goes from idle to playing.
        session.setPlaybackState(new PlaybackState.Builder().setActions(ACTIONS)
                .setState(PlaybackState.STATE_PAUSED, 0, 0f).build());
        session.setPlaybackState(new PlaybackState.Builder().setActions(ACTIONS)
                .setState(PlaybackState.STATE_PLAYING, 0, 1f).build());
        main.postDelayed(this::publish, 300);
    }

    private void play() {
        String from = session.getCurrentControllerInfo().getPackageName();
        if (WATCH.equals(from)) volume();
        Log.i(TAG, "play from " + from);
        // Playing on another device (Spotify Connect): restart Spotify so it plays here.
        if (WATCH.equals(from) && spotify != null && spotify.getPlaybackInfo() != null
                && spotify.getPlaybackInfo().getPlaybackType() == MediaController.PlaybackInfo.PLAYBACK_TYPE_REMOTE) {
            follow(null);
            new Thread(() -> {
                try { AdbShell.run("am force-stop " + SPOTIFY); } catch (Exception e) { Log.w(TAG, e); }
                main.postDelayed(this::wake, 1000);
            }).start();
            return;
        }
        if (spotify != null) spotify.getTransportControls().play();
        else wake();
    }

    private void wake() {
        for (int action : new int[]{KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP})
            sendOrderedBroadcast(new Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(SPOTIFY)
                    .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
                    .putExtra(Intent.EXTRA_KEY_EVENT, new KeyEvent(action, KeyEvent.KEYCODE_MEDIA_PLAY)), null);
    }

    private static boolean isPlaying(MediaController c) {
        PlaybackState s = c.getPlaybackState();
        return s != null && s.getState() == PlaybackState.STATE_PLAYING;
    }

    /** Spotify on the phone's own speaker is paused until the user says yes. */
    private void speakerCheck() {
        PlaybackState s = spotify == null ? null : spotify.getPlaybackState();
        if (s == null) return;
        long now = SystemClock.elapsedRealtime();
        if (s.getState() == PlaybackState.STATE_PAUSED || s.getState() == PlaybackState.STATE_STOPPED || s.getState() == PlaybackState.STATE_NONE) {
            speaker.stopped(now);
            return;
        }
        if (s.getState() != PlaybackState.STATE_PLAYING) return; // between two songs
        AudioManager audio = getSystemService(AudioManager.class);
        boolean aloud = SpeakerAsk.on(this) && audio.getMode() == AudioManager.MODE_NORMAL && !fromWatch(audio) && !headset(audio)
                && audio.getStreamVolume(AudioManager.STREAM_MUSIC) > 0
                && (spotify.getPlaybackInfo() == null || spotify.getPlaybackInfo().getPlaybackType() != MediaController.PlaybackInfo.PLAYBACK_TYPE_REMOTE);
        if (speaker.playing(aloud, now)) {
            spotify.getTransportControls().pause();
            SpeakerAsk.ask(this);
        } else if (!aloud) SpeakerAsk.close(this);
    }

    static void speakerAllowed() {
        MusicBridge b = live;
        if (b == null) return;
        b.speaker.allow(SystemClock.elapsedRealtime());
        goOn();
    }

    /** The music goes to the watch as call audio. */
    private static boolean fromWatch(AudioManager audio) {
        AudioDeviceInfo to = audio.getCommunicationDevice();
        return to != null && to.getType() == AudioDeviceInfo.TYPE_BLUETOOTH_SCO;
    }

    private static boolean headset(AudioManager audio) {
        boolean headset = false;
        for (AudioDeviceInfo d : audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
            int t = d.getType();
            boolean ears = t == AudioDeviceInfo.TYPE_WIRED_HEADSET || t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
                    || t == AudioDeviceInfo.TYPE_USB_HEADSET || t == AudioDeviceInfo.TYPE_BLE_HEADSET
                    || t == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || t == AudioDeviceInfo.TYPE_BLE_SPEAKER || t == AudioDeviceInfo.TYPE_USB_DEVICE;
            // The watch itself can show up as a Bluetooth speaker.
            if (ears && !d.getProductName().toString().contains("Watch")) headset = true;
        }
        return headset;
    }

    private void volume() {
        AudioManager audio = getSystemService(AudioManager.class);
        if (fromWatch(audio)) return; // it comes from the watch itself
        boolean headset = headset(audio);
        int half = (audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) + 1) / 2;
        int now = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
        if (!headset) audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0);
        else if (now < half) audio.setStreamVolume(AudioManager.STREAM_MUSIC, half, 0);
        Log.i(TAG, "headset=" + headset + " volume " + now + " -> " + audio.getStreamVolume(AudioManager.STREAM_MUSIC));
    }
}
