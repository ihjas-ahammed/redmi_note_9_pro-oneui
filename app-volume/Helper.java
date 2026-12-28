package dev.local.appvolume;

import android.media.*;
import android.net.*;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Root helper. One UI's sound system has a volume per app (Sound Assistant uses it), but only privileged callers may set it,
 * and only they see which app a player belongs to. Serves our own app and ends with its connection.
 * Lines: "list" answers "uid volume playing" for each app, playing ones first, and ends with "."; "set uid volume".
 */
public final class Helper {
    static final String SOCKET = "dev.local.appvolume";
    private static final int STARTED = 2, PAUSED = 3;
    private static Object audio;

    private static Object call(String name, Class<?>[] types, Object... args) throws Exception {
        try { return Class.forName("android.media.IAudioService").getMethod(name, types).invoke(audio, args); }
        catch (InvocationTargetException e) { throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e; }
    }
    private static int volume(int uid) throws Exception { return (Integer) call("getAppVolume", new Class<?>[]{int.class}, uid); }

    private static void list(PrintWriter out) throws Exception {
        Map<Integer, Boolean> apps = new LinkedHashMap<>();
        for (Object o : (List<?>) call("getActivePlaybackConfigurations", new Class<?>[0])) {
            AudioPlaybackConfiguration p = (AudioPlaybackConfiguration) o;
            int uid = (Integer) p.getClass().getMethod("getClientUid").invoke(p), state = (Integer) p.getClass().getMethod("getPlayerState").invoke(p);
            int use = p.getAudioAttributes().getUsage();
            boolean media = use == AudioAttributes.USAGE_MEDIA || use == AudioAttributes.USAGE_GAME || use == AudioAttributes.USAGE_UNKNOWN;
            if (uid % 100000 < 10000 || !media) continue;
            boolean heard = p.getAudioAttributes().getContentType() != AudioAttributes.CONTENT_TYPE_SONIFICATION && (state == STARTED || state == PAUSED);
            if (!heard && volume(uid) == 100) continue; // one that was turned down stays in reach while it is open
            apps.merge(uid, state == STARTED, Boolean::logicalOr);
        }
        for (boolean playing : new boolean[]{true, false})
            for (Map.Entry<Integer, Boolean> e : apps.entrySet())
                if (e.getValue() == playing) out.println(e.getKey() + " " + volume(e.getKey()) + " " + (playing ? 1 : 0));
        out.println(".");
    }

    // ---- a muted app still asks others to turn down for its sounds: Samsung can ignore that for one app, the one muted last

    private static final Set<Integer> muted = Collections.synchronizedSet(new LinkedHashSet<>());
    private static final Thread quiet = new Thread(() -> {
        while (true) {
            try {
                while (!settle()) Thread.sleep(250);
                Thread.sleep(Long.MAX_VALUE);
            } catch (InterruptedException changed) {
            } catch (Exception e) { System.err.println(e); return; }
        }
    });
    private static int quiet() throws Exception {
        try { return Integer.parseInt((String) call("getAudioServiceConfig", new Class<?>[]{String.class}, "sound_assistant;ignore_audio_focus")); }
        catch (NumberFormatException e) { return -1; }
    }
    /** Not in the middle of its sound: the others would never hear that they may be loud again. */
    private static boolean settle() throws Exception {
        int now = quiet(), want = -1;
        synchronized (muted) { for (int uid : muted) want = uid; }
        if (now == want) return true;
        if (want != -1) for (Object o : (List<?>) call("getFocusStack", new Class<?>[0]))
            if ((Integer) o.getClass().getMethod("getClientUid").invoke(o) == want
                    && (Integer) o.getClass().getMethod("getGainRequest").invoke(o) != AudioManager.AUDIOFOCUS_GAIN) return false;
        call("setAudioServiceConfig", new Class<?>[]{String.class}, "sound_assistant=1;ignore_audio_focus=" + (want == -1 ? 0 : 1)
                + ";uid_for_soundassistant=" + (want == -1 ? now : want));
        return true;
    }

    public static void main(String[] a) throws Exception {
        int ours = Integer.parseInt(a[0]);
        LocalServerSocket server;
        try { server = new LocalServerSocket(SOCKET); }
        catch (IOException e) { return; } // one is running already
        audio = Class.forName("android.media.IAudioService$Stub").getMethod("asInterface", Class.forName("android.os.IBinder"))
                .invoke(null, Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "audio"));
        if (quiet() != -1) muted.add(quiet()); // still set from before
        quiet.setDaemon(true);
        quiet.start();
        Thread nobody = new Thread(() -> { try { Thread.sleep(10000); } catch (InterruptedException e) { return; } System.exit(0); });
        nobody.start();
        while (true) {
            try (LocalSocket s = server.accept()) {
                if (s.getPeerCredentials().getUid() != ours) continue;
                nobody.interrupt();
                BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                PrintWriter out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8));
                for (String line; (line = in.readLine()) != null; ) {
                    String[] w = line.split(" ");
                    try {
                        if (w[0].equals("list")) list(out);
                        else if (w[0].equals("set")) {
                            int uid = Integer.parseInt(w[1]), v = Math.max(0, Math.min(100, Integer.parseInt(w[2])));
                            call("setAppVolume", new Class<?>[]{int.class, int.class, String.class}, uid, v, "com.android.shell");
                            if (v == 0 ? muted.add(uid) : muted.remove(uid)) quiet.interrupt();
                        }
                    } catch (Exception e) { if (w[0].equals("list")) out.println("."); System.err.println(line + ": " + e); }
                    out.flush();
                }
            } catch (IOException ignored) {}
            if (nobody.isInterrupted() || !nobody.isAlive()) System.exit(0);
        }
    }
}
