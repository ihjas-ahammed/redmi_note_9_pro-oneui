package dev.local.hotspot;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.media.MediaMetadata;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Looper;
import android.os.SystemClock;
import android.system.Os;
import android.util.Log;
import java.lang.reflect.Method;

/** Spotify controller for the watch-originated HFP connection. Runs in app_process. */
public final class Music {
    static final String TAG = "Hotspot123";
    static final String PACKAGE = "com.spotify.music";
    static final int HELPER_IDLE_MS = 20000;
    static final int HEARTBEAT_MS = 5000;
    static final int CANCEL_MARGIN_MS = 30000;
    static final AudioAttributes MEDIA = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA).build();
    static void log(String s) { Log.w(TAG, "music: " + s); }

    static String run(Context ctx) throws Exception {
        long timeout = android.provider.Settings.Secure.getLong(ctx.getContentResolver(),
                "telecom.user_defined_call_redirection_timeout", 5000);
        // Telecom schedules its timer before onPlaceCall. Leave time for cleanup
        // even if the helper stalls just before its last heartbeat.
        if (timeout < CANCEL_MARGIN_MS + HELPER_IDLE_MS) return "Music: redirection timeout too short";
        long deadline = SystemClock.elapsedRealtime() + (timeout - CANCEL_MARGIN_MS);
        log("session budget ms=" + (timeout - CANCEL_MARGIN_MS));
        return AdbShell.run("CLASSPATH=" + ctx.getApplicationInfo().sourceDir
                + " app_process /system/bin dev.local.hotspot.Music "
                + deadline, HELPER_IDLE_MS);
    }

    final AudioManager audio;
    final MediaSessionManager sessions;
    final int spotifyUid;
    final java.util.List<TelephonyManager> phones = new java.util.ArrayList<>();
    Music(Context c) throws Exception {
        audio = c.getSystemService(AudioManager.class);
        sessions = c.getSystemService(MediaSessionManager.class);
        // A pending redirection counts as an in-call audio mode, but no SIM
        // has a live call. Check each radio rather than Telecom's aggregate.
        TelephonyManager tm = c.getSystemService(TelephonyManager.class);
        for (SubscriptionInfo sub : c.getSystemService(SubscriptionManager.class).getActiveSubscriptionInfoList())
            phones.add(tm.createForSubscriptionId(sub.getSubscriptionId()));
        spotifyUid = c.getPackageManager().getApplicationInfo(PACKAGE, 0).uid;
    }

    boolean cellularCall() {
        for (TelephonyManager tm : phones)
            if (tm.getCallStateForSubscription() != TelephonyManager.CALL_STATE_IDLE) return true;
        return false;
    }

    MediaController spotify() {
        for (MediaController c : sessions.getActiveSessions(null))
            if (PACKAGE.equals(c.getPackageName())) return c;
        return null;
    }

    boolean routed() {
        if (audio.getMode() != AudioManager.MODE_IN_CALL) return false;
        java.util.List<AudioDeviceInfo> out = audio.getAudioDevicesForAttributes(MEDIA);
        return out.size() == 1 && out.get(0).getType() == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                && String.valueOf(out.get(0).getProductName()).startsWith("CMF Watch Pro 2");
    }

    // This One UI build sets the client gain of existing media players to zero
    // during dialing. The stream can have normal volume and still be silent.
    static final class PlayerGain {
        final Class<AudioPlaybackConfiguration> config = AudioPlaybackConfiguration.class;
        final Method uid = config.getMethod("getClientUid");
        final Method state = config.getMethod("getPlayerState");
        final Method muted = config.getMethod("getMutedBy");
        final Method proxy = config.getMethod("getPlayerProxy");
        final Method volume = proxy.getReturnType().getMethod("setVolume", float.class);
        final int started = config.getField("PLAYER_STATE_STARTED").getInt(null);
        final int clientMute = config.getField("MUTED_BY_CLIENT_VOLUME").getInt(null);

        PlayerGain() throws ReflectiveOperationException {}

        void check(Music m) throws Exception {
            for (AudioPlaybackConfiguration p : m.audio.getActivePlaybackConfigurations()) {
                if ((int)uid.invoke(p) != m.spotifyUid || (int)state.invoke(p) != started
                        || p.getAudioAttributes().getUsage() != AudioAttributes.USAGE_MEDIA
                        || (int)muted.invoke(p) != clientMute) continue;
                Object player = proxy.invoke(p);
                if (player != null && m.routed()) {
                    volume.invoke(player, 0.65f);
                    log("restored Spotify player gain on CMF");
                }
            }
        }
    }

    static boolean local(MediaController c) {
        MediaController.PlaybackInfo info = c.getPlaybackInfo();
        return info != null && info.getPlaybackType() == MediaController.PlaybackInfo.PLAYBACK_TYPE_LOCAL;
    }

    static int state(MediaController c) {
        PlaybackState s = c == null ? null : c.getPlaybackState();
        return s == null ? PlaybackState.STATE_NONE : s.getState();
    }

    String play(long deadline) throws Exception {
        long start = SystemClock.elapsedRealtime();
        long nextHeartbeat = start;
        while (!routed() && SystemClock.elapsedRealtime() - start < 3000) Thread.sleep(100);
        log("initial mode=" + audio.getMode() + " watch=" + routed()
                + " volume=" + audio.getStreamVolume(AudioManager.STREAM_MUSIC));
        if (cellularCall()) return "Music: phone busy";
        if (!routed()) return "Music: no CMF audio route";
        PlayerGain gain = new PlayerGain();
        MediaController c = spotify();
        if (state(c) == PlaybackState.STATE_NONE) {
            new ProcessBuilder("/system/bin/am", "start", "-a", "android.intent.action.MAIN",
                    "-c", "android.intent.category.LAUNCHER", "-n", PACKAGE + "/.MainActivity").start();
            for (int i=0; i<60 && routed() && state(c=spotify())==PlaybackState.STATE_NONE; i++)
                Thread.sleep(200);
        }
        if (c == null || state(c)==PlaybackState.STATE_NONE) return "Music: open a track in Spotify first";
        if (!local(c)) return "Music: Spotify is on another device";
        boolean playing = false;
        long expectedEnd = 0, nextRadioCheck = 0;
        int lastState = -1;
        boolean advancing = false;
        long nextPlay = 0, nextLog = 0, pausedSince = 0, nextCheck = 0;
        try {
            while (SystemClock.elapsedRealtime()<deadline && routed()) {
                long now = SystemClock.elapsedRealtime();
                // AdbShell trims whitespace from the response. Only the playback
                // loop can renew the socket timeout, so a stuck loop fails closed.
                if (now >= nextHeartbeat) {
                    System.out.println();
                    if (System.out.checkError()) return "Music: controller disconnected";
                    nextHeartbeat = now + HEARTBEAT_MS;
                }
                if (now >= nextRadioCheck) {
                    if (cellularCall()) return "Music: phone busy";
                    nextRadioCheck = now + 750;
                }
                PlaybackState playback = c.getPlaybackState();
                if (playback == null || playback.getState() == PlaybackState.STATE_NONE) {
                    MediaController replacement = spotify();
                    if (replacement != null) {
                        c = replacement;
                        playback = c.getPlaybackState();
                    }
                }
                int s = playback == null ? PlaybackState.STATE_NONE : playback.getState();
                if (s != PlaybackState.STATE_NONE && !local(c))
                    return "Music: Spotify moved to another device";
                if (s != lastState || now >= nextLog) {
                    log("Spotify state=" + s + " active=" + audio.isMusicActive()
                            + " elapsed=" + (now - start) + " untilEnd=" + (expectedEnd - now));
                    nextLog = now + 30000;
                    lastState = s;
                }
                if (s == PlaybackState.STATE_PLAYING) {
                    playing = true;
                    pausedSince = 0;
                    advancing = false;
                    if (now >= nextCheck) {
                        gain.check(this);
                        MediaMetadata meta = c.getMetadata();
                        long duration = meta == null ? 0 : meta.getLong(MediaMetadata.METADATA_KEY_DURATION);
                        long timestamp = playback.getLastPositionUpdateTime();
                        expectedEnd = duration > 0 && timestamp > 0 && playback.getPlaybackSpeed() > 0
                                ? timestamp + Math.round((duration - playback.getPosition())
                                        / playback.getPlaybackSpeed()) : 0;
                        nextCheck = now + 1000;
                    }
                } else if (playing) {
                    if (pausedSince == 0) {
                        pausedSince = now;
                        advancing = expectedEnd > 0 && Math.abs(now - expectedEnd) < 5000;
                        nextPlay = now + 1200;
                    }
                    long gap = now - pausedSince;
                    if (advancing) {
                        // At song boundaries Spotify can sit at zero while Telecom
                        // owns focus. Never resume an ordinary mid-song pause.
                        if (gap > 15000) break;
                        if (now >= nextPlay && (s == PlaybackState.STATE_PAUSED
                                || s == PlaybackState.STATE_STOPPED) && playback.getPosition() <= 1000) {
                            log("resuming next track");
                            c.getTransportControls().play();
                            nextPlay = now + 3000;
                        }
                    } else if (gap > (s == PlaybackState.STATE_PAUSED ? 1500 : 10000)) break;
                } else if (now-start > 20000) {
                    return "Music: Spotify did not start";
                } else if (now >= nextPlay) {
                    c.getTransportControls().play();
                    nextPlay = now + 3000;
                }
                Thread.sleep(250);
            }
            if (SystemClock.elapsedRealtime() >= deadline) return "Music: dial 1 again to continue";
            return playing ? "Music stopped" : "Music: watch disconnected";
        } finally {
            if (local(c)) c.getTransportControls().pause();
            Thread.sleep(200);
        }
    }

    public static void main(String[] args) throws Exception {
        Os.setgid(1000);
        Os.setuid(1000);
        Looper.prepareMainLooper();
        Class<?> at = Class.forName("android.app.ActivityThread");
        at.getMethod("initializeMainlineModules").invoke(null);
        Context ctx = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        try {
            System.out.println(new Music(ctx).play(Long.parseLong(args[0])));
        } catch (Exception e) {
            Log.w(TAG, "Spotify control failed", e);
            System.out.println("Music: Spotify control failed");
        }
        System.exit(0);
    }
}
