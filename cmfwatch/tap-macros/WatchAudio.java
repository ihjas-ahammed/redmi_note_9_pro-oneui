package dev.local.macros;

import android.app.ActivityManager;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.os.Looper;
import android.os.SystemClock;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.util.Log;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Only used by Root.run for a macro dialled from the watch. The pending
 * redirection owns the SCO link. Never open an independent call or change
 * the phone's stream volumes. */
final class WatchAudio implements AutoCloseable {
    static final String OPTION = "watchaudio";
    private static final String TAG = "TapMacrosAudio";
    private static final AudioAttributes MEDIA = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA).build();
    private static final long FIRST_SOUND_MS = 7000, IDLE_MS = 2500;
    private final AudioManager audio;
    private final ActivityManager apps;
    private final List<TelephonyManager> radios = new ArrayList<>();
    private final int targetUid;
    private final Set<Integer> homeTargets = new HashSet<>();
    private final long deadline;
    private final OutputStream handoff;
    private final Thread runner = Thread.currentThread();
    private final Thread monitor = new Thread(this::monitor, "watch-audio");
    private volatile boolean closed;
    private volatile String failure;
    private volatile long tapsFinished = -1;

    // These player APIs are present on the phone but hidden in the public SDK.
    private final Class<AudioPlaybackConfiguration> config = AudioPlaybackConfiguration.class;
    private final Method uid = config.getMethod("getClientUid");
    private final Method state = config.getMethod("getPlayerState");
    private final Method muted = config.getMethod("getMutedBy");
    private final Method proxy = config.getMethod("getPlayerProxy");
    private final Method volume = proxy.getReturnType().getMethod("setVolume", float.class);
    private final Method pause = proxy.getReturnType().getMethod("pause");
    private final int started = config.getField("PLAYER_STATE_STARTED").getInt(null);
    private final int clientMute = config.getField("MUTED_BY_CLIENT_VOLUME").getInt(null);
    private final List<Object> current = new ArrayList<>();

    static WatchAudio start(String pkg, long start, OutputStream handoff) throws Exception {
        Looper.prepareMainLooper();
        Class<?> at = Class.forName("android.app.ActivityThread");
        at.getMethod("initializeMainlineModules").invoke(null);
        Context ctx = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        WatchAudio watch = new WatchAudio(ctx, pkg, start, handoff);
        watch.monitor.setDaemon(true);
        watch.monitor.start();
        return watch;
    }

    private WatchAudio(Context c, String pkg, long start, OutputStream handoff) throws Exception {
        this.handoff = handoff;
        // app_process runs as root for touchscreen access. Its synthetic
        // ActivityThread isn't registered as a Settings provider caller.
        String value = Root.sh("/system/bin/settings get secure telecom.user_defined_call_redirection_timeout");
        if (!value.matches("[0-9]+")) throw new IOException("Cannot read Telecom timeout");
        long timeout = Long.parseLong(value);
        if (timeout < 50000) throw new IOException("Watch redirection timeout is too short");
        deadline = start + timeout - 30000;
        audio = c.getSystemService(AudioManager.class);
        apps = c.getSystemService(ActivityManager.class);
        targetUid = pkg == null ? -1 : c.getPackageManager().getApplicationInfo(pkg, 0).uid;
        TelephonyManager tm = c.getSystemService(TelephonyManager.class);
        for (SubscriptionInfo s : c.getSystemService(SubscriptionManager.class).getActiveSubscriptionInfoList())
            radios.add(tm.createForSubscriptionId(s.getSubscriptionId()));
        long until = now() + 3500;
        while (!routed() && now() < until) Thread.sleep(100);
        if (!routed()) throw new IOException("Dial this macro from the CMF watch");
        Log.i(TAG, "Watch audio ready");
    }

    private static long now() { return SystemClock.elapsedRealtime(); }

    private static boolean watch(AudioDeviceInfo d) {
        return d != null && d.getType() == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                && String.valueOf(d.getProductName()).startsWith("CMF Watch Pro 2");
    }

    private boolean routed() {
        if (audio.getMode() != AudioManager.MODE_IN_CALL) return false;
        for (TelephonyManager tm : radios)
            if (tm.getCallStateForSubscription() != TelephonyManager.CALL_STATE_IDLE) return false;
        List<AudioDeviceInfo> out = audio.getAudioDevicesForAttributes(MEDIA);
        return out.size() == 1 && watch(out.get(0));
    }

    // A Home-start macro has no package in its metadata. Only follow a player
    // seen in a foreground app, even if that app later moves to the background.
    private boolean belongsToMacro(int id) {
        if (targetUid >= 0) return id == targetUid;
        if (id < 10000) return false;
        if (homeTargets.contains(id)) return true;
        List<ActivityManager.RunningAppProcessInfo> processes = apps.getRunningAppProcesses();
        if (processes != null) for (ActivityManager.RunningAppProcessInfo p : processes) {
            if (p.uid == id && p.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND) {
                homeTargets.add(id);
                return true;
            }
        }
        return false;
    }

    private boolean sample() throws Exception {
        current.clear();
        boolean active = false;
        for (AudioPlaybackConfiguration p : audio.getActivePlaybackConfigurations()) {
            if ((int)state.invoke(p) != started) continue;
            int use = p.getAudioAttributes().getUsage();
            if (use == AudioAttributes.USAGE_VOICE_COMMUNICATION) {
                if (!watch(audio.getCommunicationDevice())) continue;
            } else if (use != AudioAttributes.USAGE_MEDIA && use != AudioAttributes.USAGE_UNKNOWN
                    && use != AudioAttributes.USAGE_GAME) continue;
            if (!belongsToMacro((int)uid.invoke(p))) continue;
            active = true;
            Object player = proxy.invoke(p);
            if (player == null) continue;
            current.add(player);
            // One UI mutes existing players at dial time. Leave user volume,
            // stream mute and every other application's players alone.
            if ((int)muted.invoke(p) == clientMute && routed()) volume.invoke(player, 0.65f);
        }
        return active;
    }

    private void monitor() {
        long lastSound = -1, heartbeat = 0;
        try {
            while (!closed) {
                long t = now();
                if (t >= deadline) throw new IOException("Watch session expired");
                if (!routed()) throw new IOException("Watch audio disconnected or phone busy");
                if (t >= heartbeat) {
                    // Keep Call Toggles' loopback ADB read alive for long clips.
                    if (handoff != null) handoff.write(2);
                    else {
                        System.out.println();
                        if (System.out.checkError()) throw new IOException("Controller disconnected");
                    }
                    heartbeat = t + 5000;
                }
                if (sample()) lastSound = t;
                long done = tapsFinished;
                if (done >= 0 && idle(t, done, lastSound)) {
                    Log.i(TAG, lastSound < 0 ? "No media started" : "Playback finished");
                    return;
                }
                Thread.sleep(200);
            }
        } catch (Exception e) {
            if (closed) return;
            failure = "Watch audio: " + e.getMessage();
            Log.w(TAG, failure);
            for (Object player : current) {
                try { pause.invoke(player); } catch (Exception ignored) {}
            }
            runner.interrupt();
        }
    }

    static boolean idle(long now, long done, long lastSound) {
        if (lastSound < 0) return now - done >= FIRST_SOUND_MS;
        return now - Math.max(done, lastSound) >= IDLE_MS;
    }

    void awaitIdle() throws Exception {
        tapsFinished = now();
        Log.i(TAG, "Taps finished, waiting for watch audio");
        monitor.join();
        if (failure != null) throw new IOException(failure);
    }

    @Override public void close() {
        closed = true;
        monitor.interrupt();
    }
}
