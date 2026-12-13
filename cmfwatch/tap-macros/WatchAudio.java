package dev.local.macros;

import android.app.ActivityManager;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.media.AudioRecordingConfiguration;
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
 * redirection owns the SCO link. Only an explicit script option links media
 * volume to the hands-free volume. */
final class WatchAudio implements AutoCloseable {
    static final String OPTION = "watchaudio";
    static final String MIC = "watchmic";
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
    private final WatchScript script;
    private final Method recordingUid;
    private boolean requestedMic;
    private int scoStream = -1;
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

    // Start the local session while the watch still owns SCO. Returning to
    // Call Toggles then cancels the original pending redirection.
    static String launch(boolean recorder, boolean mute, int slot) throws Exception {
        return launch(recorder, mute, slot, false, false);
    }

    static String launch(boolean recorder, boolean mute, int slot, boolean note, boolean voice) throws Exception {
        try (WatchAudio w = new WatchAudio(ReplayPower.context(), null, now(), null, false, null)) {
            w.selectMic();
            String token = (recorder ? "" : note ? "macro-note-" : "macro-") + java.util.UUID.randomUUID();
            java.io.File flag = ProfileReset.flag(token);
            String activity = recorder ? "dev.local.watchrecorder/.Main$Start" : "dev.local.macros/.LinkStart";
            if (slot >= 0) activity = "dev.local.watchrecorder/.Playback";
            java.io.File empty = new java.io.File(flag + ".empty");
            String result = Root.sh("am start -W -f 0x10008000 -n '" + activity + "' --es token " + token
                    + " --ez mute " + mute + " --ez voice " + voice + " --ei slot " + slot);
            if (result.contains("Error")) throw new IOException("Cannot start " + activity);
            long until = now() + 6500;
            while (!flag.exists() && !empty.exists() && now() < until && w.cellularIdle()) Thread.sleep(80);
            if (empty.exists()) {
                empty.delete();
                throw new IOException("No recording for 45" + slot);
            }
            if (!flag.exists()) throw new IOException("Watch session did not connect");
            ProfileReset.schedule(token);
            return token;
        }
    }

    static WatchAudio start(String pkg, long start, OutputStream handoff, boolean mic, WatchScript script) throws Exception {
        Context ctx = ReplayPower.context();
        WatchAudio watch = new WatchAudio(ctx, pkg, start, handoff, mic, script);
        try {
            if (mic && Root.session == null) watch.selectMic();
            watch.monitor.setDaemon(true);
            watch.monitor.start();
            return watch;
        } catch (Exception e) {
            watch.close();
            throw e;
        }
    }

    private WatchAudio(Context c, String pkg, long start, OutputStream handoff, boolean mic, WatchScript script) throws Exception {
        this.handoff = handoff;
        this.script = script;
        recordingUid = mic ? AudioRecordingConfiguration.class.getMethod("getClientUid") : null;
        if (script != null) {
            // Some ROMs alias SCO to voice call, others keep a separate index.
            try { scoStream = AudioManager.class.getField("STREAM_BLUETOOTH_SCO").getInt(null); }
            catch (ReflectiveOperationException ignored) {}
        }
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

    boolean cellularIdle() {
        for (TelephonyManager tm : radios)
            if (tm.getCallStateForSubscription() != TelephonyManager.CALL_STATE_IDLE) return false;
        return true;
    }

    private boolean routed() {
        if (!cellularIdle()) return false;
        if (Root.session != null) return Root.session.exists()
                && audio.getMode() == AudioManager.MODE_IN_COMMUNICATION && watch(audio.getCommunicationDevice());
        if (audio.getMode() != AudioManager.MODE_IN_CALL) return false;
        List<AudioDeviceInfo> out = audio.getAudioDevicesForAttributes(MEDIA);
        return out.size() == 1 && watch(out.get(0));
    }

    // Android pairs the selected communication sink with its headset source.
    // Keep Telecom's mode and the user's mute state. Only the target app records.
    private void selectMic() throws Exception {
        for (AudioDeviceInfo d : audio.getAvailableCommunicationDevices()) {
            if (!watch(d)) continue;
            requestedMic = audio.setCommunicationDevice(d);
            break;
        }
        long until = now() + 2000;
        while (requestedMic && !watch(audio.getCommunicationDevice()) && now() < until)
            Thread.sleep(80);
        if (!requestedMic || !watch(audio.getCommunicationDevice()) || !routed())
            throw new IOException("CMF communication route unavailable");
        Log.i(TAG, "CMF communication device selected");
    }

    private boolean capturing() throws Exception {
        if (recordingUid == null || script != null) return false;
        for (AudioRecordingConfiguration r : audio.getActiveRecordingConfigurations()) {
            if (!belongsToMacro((int) recordingUid.invoke(r))) continue;
            AudioDeviceInfo device = r.getAudioDevice();
            if (device != null && device.getType() != AudioDeviceInfo.TYPE_BLUETOOTH_SCO)
                throw new IOException("App is using a different microphone");
            return true;
        }
        return false;
    }

    private void controls() {
        int voice = audio.getStreamVolume(AudioManager.STREAM_VOICE_CALL);
        int sco = -1;
        if (scoStream >= 0) {
            try { sco = audio.getStreamVolume(scoStream); }
            catch (IllegalArgumentException e) { scoStream = -1; }
        }
        int media = AudioManager.STREAM_MUSIC;
        boolean muted = audio.isMicrophoneMute() ||
                (Root.session != null && new java.io.File(Root.session.getPath() + ".muted").exists());
        int change = script.sample(voice, sco, muted, audio.getStreamVolume(media));
        if (change != 0 && !audio.isStreamMute(media) && routed()) {
            audio.adjustStreamVolume(media, change > 0 ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, 0);
        }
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
                if (!routed() || (requestedMic && !watch(audio.getCommunicationDevice()))) {
                    if (script != null && cellularIdle()) {
                        script.end();
                        runner.interrupt();
                        return;
                    }
                    throw new IOException("Watch audio disconnected or phone busy");
                }
                if (t >= heartbeat) {
                    // Keep Call Toggles' loopback ADB read alive for long clips.
                    if (Root.session != null) {
                        if (!Root.session.setLastModified(System.currentTimeMillis()))
                            throw new IOException("Watch session closed");
                    } else if (handoff != null) handoff.write(2);
                    else {
                        System.out.println();
                        if (System.out.checkError()) throw new IOException("Controller disconnected");
                    }
                    heartbeat = t + 5000;
                }
                if (script != null) controls();
                boolean active = sample();
                if (capturing() || active) lastSound = t;
                long done = tapsFinished;
                if (done >= 0 && idle(t, done, lastSound)) {
                    Log.i(TAG, lastSound < 0 ? "No media started" : "Playback finished");
                    return;
                }
                Thread.sleep(script == null ? 200 : 100);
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

    String failure() { return failure; }

    @Override public void close() {
        closed = true;
        Root.endSession();
        monitor.interrupt();
        if (requestedMic) audio.clearCommunicationDevice();
    }
}
