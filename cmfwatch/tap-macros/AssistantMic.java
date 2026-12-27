package dev.local.macros;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.*;
import android.os.SystemClock;
import android.util.Log;
import java.io.IOException;

/**
 * The watch's microphone without a call. Pressing Assistant on the watch asks the phone for voice control, which goes
 * to Muse Watch. With its setting watch_mic_mode on, it only opens the microphone and starts nothing. Pressing
 * Assistant again closes it. The setting is put back as it was afterwards.
 */
final class AssistantMic {
    private static final String TRIGGER = "am start -a android.intent.action.VOICE_COMMAND -n dev.local.musebridge/.Trigger >/dev/null 2>&1";
    private final Context c;
    private final AudioManager audio;
    private boolean armed;

    AssistantMic(Context c) {
        this.c = c;
        audio = c.getSystemService(AudioManager.class);
    }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("assistant", 0); }

    /** From now on Assistant opens the microphone. Not on the main thread. */
    void arm() throws IOException {
        if (armed) return;
        String was = AdbShell.run("settings get global watch_mic_mode").trim();
        // Kept, so a mode that was killed cannot leave the setting on for good.
        if (!prefs(c).contains("was")) prefs(c).edit().putString("was", was.equals("1") ? "1" : "0").commit();
        AdbShell.run("settings put global watch_mic_mode 1");
        armed = true;
    }

    /** The watch's microphone as an input, or null while it is closed. */
    AudioDeviceInfo input() {
        AudioDeviceInfo to = audio.getCommunicationDevice();
        if (to == null || to.getType() != AudioDeviceInfo.TYPE_BLUETOOTH_SCO) return null;
        for (AudioDeviceInfo d : audio.getDevices(AudioManager.GET_DEVICES_INPUTS))
            if (d.getType() == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) return d;
        return null;
    }

    /** Closes the microphone if it is open and puts the setting back. Not on the main thread. */
    void release() {
        try {
            if (armed && input() != null && audio.getMode() == AudioManager.MODE_IN_COMMUNICATION) {
                AdbShell.run(TRIGGER);
                for (int i = 0; i < 20 && input() != null; i++) SystemClock.sleep(100);
            }
        } catch (IOException e) { Log.w("AssistantMic", e); }
        armed = false;
        restore(c);
    }

    static void restore(Context c) {
        String was = prefs(c).getString("was", null);
        if (was == null) return;
        try {
            AdbShell.run("settings put global watch_mic_mode " + was);
            prefs(c).edit().remove("was").commit();
        } catch (IOException e) { Log.w("AssistantMic", e); }
    }
}
