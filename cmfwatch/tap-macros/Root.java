package dev.local.macros;

import java.io.*;
import java.nio.*;
import java.util.*;
import dev.local.macros.WatchScript.Action;

/**
 * Root helper, run with: CLASSPATH=<apk> app_process /system/bin dev.local.macros.Root <cmd> ...
 *   record <file>          record raw touchscreen events until Volume Down is pressed (or the stop file)
 *   play <name|file> [speed]   replay with the original timing (speed 2 = twice as fast)
 * A macro file is: int magic, int count, then count x
 * { long t_us (relative), short type, short code, int value }.
 */
public final class Root {
    static final int MAGIC = 0x434d4154;
    static final String DIR = "/data/data/dev.local.macros/files/macros/";
    static final int EV_SYN = 0, EV_KEY = 1, EV_ABS = 3;
    static final int BTN_TOUCH = 0x14a, KEY_VOLUMEDOWN = 114, ABS_MT_POSITION_X = 53, ABS_MT_TRACKING_ID = 57;

    static String touchDev;
    static final List<String> keyDevs = new ArrayList<>();

    static void findDevices() throws IOException {
        String name = "", handlers = "", abs = "", key = "";
        try (BufferedReader r = new BufferedReader(new FileReader("/proc/bus/input/devices"))) {
            String l;
            while (true) {
                l = r.readLine();
                if (l == null || l.isEmpty()) {
                    String ev = null;
                    for (String h : handlers.split(" ")) if (h.startsWith("event")) ev = "/dev/input/" + h;
                    if (ev != null) {
                        if (!abs.isEmpty()) {
                            String[] w = abs.trim().split(" ");
                            long low = Long.parseUnsignedLong(w[w.length - 1], 16);
                            if (((low >>> ABS_MT_POSITION_X) & 1) == 1 && touchDev == null) touchDev = ev;
                        }
                        if (name.contains("gpio-keys") || hasBit(key, KEY_VOLUMEDOWN)) keyDevs.add(ev);
                    }
                    name = ""; handlers = ""; abs = ""; key = "";
                    if (l == null) break;
                } else if (l.startsWith("N: Name=")) name = l.substring(8);
                else if (l.startsWith("H: Handlers=")) handlers = l.substring(12);
                else if (l.startsWith("B: ABS=")) abs = l.substring(7);
                else if (l.startsWith("B: KEY=")) key = l.substring(7);
            }
        }
        if (touchDev == null) throw new IOException("no touchscreen found");
    }

    /** `touch` this file to stop a running record/play (app_process does not run shutdown hooks on SIGTERM). */
    static volatile File session;

    static void endSession() {
        if (session != null) session.delete();
    }

    static final File STOP = new File("/data/local/tmp/macro.stop");

    static void stopWatcher(final Runnable onStop) {
        STOP.delete();
        Thread t = new Thread(() -> {
            while (!STOP.exists()) { try { Thread.sleep(150); } catch (InterruptedException e) { return; } }
            STOP.delete();
            onStop.run();
        });
        t.setDaemon(true);
        t.start();
    }

    /** Bit n of a /proc/bus/input/devices bitmap (hex words, most significant first, 64 bits each). */
    static boolean hasBit(String map, int n) {
        String[] w = map.trim().split(" ");
        int idx = w.length - 1 - n / 64;
        if (map.trim().isEmpty() || idx < 0) return false;
        return ((Long.parseUnsignedLong(w[idx], 16) >>> (n % 64)) & 1) == 1;
    }

    static String path(String n) { return n.contains("/") ? n : DIR + n + ".mac"; }

    // ---------------------------------------------------------------- record
    static final List<long[]> events = Collections.synchronizedList(new ArrayList<>());
    static boolean saved;
    static String outFile;

    // All injectors and recorders operate on the same touchscreen. A matching
    // handoff joins its existing owner before trying to acquire this lock.
    private static java.nio.channels.FileLock owner;
    static void claim() throws IOException {
        owner = new FileOutputStream(DIR + ".input.lock", true).getChannel().tryLock();
        if (owner == null) throw new IOException("A macro is already running");
    }

    static void record(String file, boolean group) throws Exception {
        claim();
        outFile = file;
        findDevices();
        reader(touchDev, false);
        for (String k : keyDevs) reader(k, true);
        System.out.println("recording " + touchDev);
        if (group) {
            // Keep this take attached to the overlay. Discard input if its
            // owner disappears. Only an explicit save or Volume Down commits.
            File flag = new File(file + ".take");
            int ticks = 0;
            while (flag.exists()) {
                if (flag.length() > 0) { save(false); return; }
                if (ticks++ % 20 == 0) {
                    System.out.println();
                    if (System.out.checkError()) return;
                }
                Thread.sleep(100);
            }
            return;
        }
        stopWatcher(() -> { save(false); System.exit(0); });
        Thread.sleep(Long.MAX_VALUE);
    }

    static void reader(final String dev, final boolean keys) {
        Thread t = new Thread(() -> {
            try (DataInputStream in = new DataInputStream(new FileInputStream(dev))) {
                byte[] b = new byte[24];
                ByteBuffer bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
                while (true) {
                    in.readFully(b);
                    long us = bb.getLong(0) * 1000000L + bb.getLong(8);
                    int type = bb.getShort(16) & 0xffff, code = bb.getShort(18) & 0xffff, value = bb.getInt(20);
                    if (keys) {
                        if (type == EV_KEY && code == KEY_VOLUMEDOWN && value == 1) { save(true); System.exit(0); }
                    } else events.add(new long[]{us, type, code, value});
                }
            } catch (IOException e) { System.err.println(dev + ": " + e); }
        });
        t.setDaemon(true);
        t.start();
    }

    static synchronized void save(boolean byKey) {
        if (saved) return;
        saved = true;
        List<long[]> ev;
        synchronized (events) { ev = new ArrayList<>(events); }
        // split into packets (ended by SYN_REPORT)
        List<List<long[]>> packets = new ArrayList<>();
        List<long[]> cur = new ArrayList<>();
        for (long[] e : ev) {
            cur.add(e);
            if (e[1] == EV_SYN && e[2] == 0) { packets.add(cur); cur = new ArrayList<>(); }
        }
        int first = -1, last = -1;
        for (int i = 0; i < packets.size(); i++)
            for (long[] e : packets.get(i))
                if (e[1] == EV_KEY && e[2] == BTN_TOUCH && e[3] == 1) { if (first < 0) first = i; last = i; }
        if (first < 0) { System.err.println("no touches recorded, nothing saved"); return; }
        // Leading packets are the tail of the "Record" tap. A stop by the app button ends with
        // the "Stop" tap, so drop the last contact; a Volume Down stop has no such tap.
        int end = byKey ? packets.size() : last;
        if (end <= first) { System.err.println("nothing to save"); return; }
        long t0 = packets.get(first).get(0)[0];
        try (DataOutputStream o = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(outFile)))) {
            int n = 0;
            for (int i = first; i < end; i++) n += packets.get(i).size();
            o.writeInt(MAGIC); o.writeInt(n);
            for (int i = first; i < end; i++)
                for (long[] e : packets.get(i)) { o.writeLong(e[0] - t0); o.writeShort((int) e[1]); o.writeShort((int) e[2]); o.writeInt((int) e[3]); }
        } catch (IOException e) { System.err.println("save failed: " + e); return; }
        new File(outFile).setReadable(true, false);
        System.out.println("saved " + outFile + " (" + (end - first) + " packets)");
    }

    // ---------------------------------------------------------------- run (headless: open app, play, close)
    static String sh(String cmd) throws Exception {
        Process p = new ProcessBuilder("sh", "-c", cmd).redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes()).trim();
        p.waitFor();
        return out;
    }

    static Properties meta(String name) {
        Properties p = new Properties();
        File f = new File(DIR + name + ".meta");
        if (f.exists()) try (Reader r = new InputStreamReader(new FileInputStream(f), "UTF-8")) { p.load(r); } catch (IOException ignored) { }
        return p;
    }

    /** Opens the app like a user would and waits until it has focus and has finished drawing. */
    static void openApp(String pkg, String act, boolean fresh) throws Exception {
        // Resuming an app that is already in front: run the action right away.
        if (!fresh && pkg.equals(focusedPackage())) return;
        sh(launchCommand(pkg, act, fresh));
        for (int i = 0; i < 40; i++) {
            if (sh("dumpsys window | grep -m1 mCurrentFocus").contains(pkg)) break;
            Thread.sleep(300);
        }
        Thread.sleep(1500);
    }

    /** Restart from scratch, or bring the running app back the way a launcher tap does. */
    static String launchCommand(String pkg, String act, boolean fresh) {
        if (fresh) return "am force-stop " + pkg + "; am start -n " + pkg + "/" + act;
        return "am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -f 0x10200000 -n "
                + pkg + "/" + act;
    }

    /** The words Gboard has learned from you, letters only. They go to Tap Macros on this phone and nowhere else. */
    static void gboard() throws IOException {
        java.util.TreeSet<String> words = new java.util.TreeSet<>();
        File[] files = new File("/data/data/com.google.android.inputmethod.latin/files/personal/userhistory").listFiles();
        if (files != null) for (File f : files) {
            try {
                Marisa.keys(java.nio.file.Files.readAllBytes(f.toPath()), k -> {
                    String w = new String(k, java.nio.charset.StandardCharsets.UTF_8).toLowerCase(java.util.Locale.ROOT);
                    if (w.matches("[a-z]{1,16}")) words.add(w);
                });
            } catch (RuntimeException e) { System.err.println("format changed: " + e); }
        }
        System.out.println("words:" + String.join(" ", words) + ":end");
    }

    /** Stopping the service also stops the watch's key stream, which saves its battery. */
    static void toggleKeys() throws Exception {
        String service = "dev.local.macros/.WatchKeys";
        boolean on = sh("dumpsys activity services " + service).contains("ServiceRecord");
        sh(on ? "am stop-service -n " + service : "am start-foreground-service -a run -n " + service);
        System.out.println("Watch shortcuts " + (on ? "OFF" : "ON"));
    }

    static double speed(Properties m) {
        try {
            double value = Double.parseDouble(m.getProperty("speed", "1"));
            if (value >= 0.5 && value <= 3) return value;
        } catch (NumberFormatException ignored) {}
        return 1;
    }

    static String focusedPackage() throws Exception {
        return parseFocus(sh("dumpsys window | grep -m1 mCurrentFocus"));
    }

    static String parseFocus(String focus) {
        java.util.regex.Matcher match = java.util.regex.Pattern.compile(" ([A-Za-z0-9_.]+)/").matcher(focus);
        return match.find() ? match.group(1) : "";
    }

    static void runScript(Properties m) throws Exception {
        long started = android.os.SystemClock.elapsedRealtime();
        Map<Action, String> names = new EnumMap<>(Action.class);
        for (Action a : Action.values()) {
            String name = WatchScript.recording(m, a);
            if (name.isEmpty()) continue;
            if (!name.matches("[A-Za-z0-9_-]+") || !new File(path(name)).isFile())
                throw new IOException("Missing recording for " + a.label);
            names.put(a, name);
        }
        if (names.isEmpty() && !"1".equals(m.getProperty(WatchScript.LINK_VOLUME))
                && !"1".equals(m.getProperty(WatchAudio.MIC)))
            throw new IOException("Assign a recording to this script first");
        Properties start = names.containsKey(Action.START) ? meta(names.get(Action.START)) : new Properties();
        String pkg = start.getProperty("pkg");
        WatchScript script = new WatchScript(m);
        try (WatchAudio audio = WatchAudio.start(pkg, started, null, "1".equals(m.getProperty(WatchAudio.MIC)), script)) {
            boolean ready = false;
            String target = pkg;
            try {
                if (pkg != null) openApp(pkg, start.getProperty("act"), !"0".equals(start.getProperty("fresh")));
                if (names.containsKey(Action.START)) {
                    if (pkg != null && !pkg.equals(focusedPackage())) throw new IOException("App did not open");
                    play(names.get(Action.START), speed(start), false, null);
                }
                if (target == null) target = focusedPackage();
                ready = true;
                script.arm();
                while (true) {
                    Action action = script.take();
                    android.util.Log.i("TapMacrosAudio", "Watch script event " + action);
                    String name = names.get(action);
                    if (name == null || target.isEmpty() || !target.equals(focusedPackage())) continue;
                    boolean mute = action == Action.MUTE || action == Action.UNMUTE;
                    if (mute) script.muteTap(true);
                    try { play(name, speed(meta(name)), false, null); }
                    finally { if (mute) script.muteTap(false); }
                }
            } catch (InterruptedException e) {
                if (!script.ended()) throw new IOException(audio.failure() == null ? "Script stopped" : audio.failure());
            } finally {
                release();
            }
            // Only a watch disconnect can trigger End. Never tap over a real
            // phone call, a lock screen or another app that has taken focus.
            String end = names.get(Action.END);
            if (ready && end != null && !target.isEmpty() && audio.cellularIdle()) {
                Thread.sleep(250);
                if (target.equals(focusedPackage()) && audio.cellularIdle())
                    play(end, speed(meta(end)), false, null);
                else System.out.println("Skipped End call because the app lost focus or phone is busy");
            }
        }
    }

    /** run <name> [delaySeconds]: [delay], open the app, play at the saved speed, then optionally close the app. */
    static void run(String name, int delay, boolean deferSleep, Properties m) throws Exception {
        for (String mode : WatchMode.ALL) if ("1".equals(m.getProperty(mode))) { // dial 66, 33 or 44: the service turns it on or off
            sh("am start-foreground-service -a " + mode + " -n dev.local.macros/.WatchKeys");
            return;
        }
        String go = m.getProperty("cursor", ""); // dial 662, 6621 or 663: the same mode, beginning in WhatsApp or Claude
        if (go.matches("whatsapp|search|claude")) {
            sh("am start-foreground-service -a cursor -n dev.local.macros/.WatchKeys --es go " + go);
            return;
        }
        String photo = m.getProperty("photo"); // dial 77 and what follows it: "0" newest, "1/5" the middle of the one before
        if (photo != null) {
            sh("am start-foreground-service -n dev.local.macros/.PhotoFace --ei n " + (photo.equals("clear") ? PhotoFace.CLEAR : photo.charAt(0) - '0') + " --ei cut " + (photo.startsWith("/", 1) ? photo.charAt(2) - '0' : 0));
            return;
        }
        if ("1".equals(m.getProperty("keys"))) { toggleKeys(); return; }
        long t0 = System.currentTimeMillis();
        if (deferSleep && session == null && Handoff.request(name).exists()) {
            // A local run is waiting for this code. Do not repeat its gestures.
            try { Handoff.join(name); }
            catch (IOException e) { System.out.println("Watch audio: " + e.getMessage()); }
            return;
        }
        claim();
        int slot = WatchScript.playbackSlot(m);
        if (slot >= 0) {
            if (!deferSleep || session != null) throw new IOException("Dial from the watch");
            WatchAudio.launch(true, false, slot);
            System.out.println("Watch playback · 45" + slot);
            return;
        }
        boolean script = WatchScript.isScript(m);
        boolean mic = "1".equals(m.getProperty(WatchAudio.MIC));
        if (deferSleep && session == null && (script || (mic && "1".equals(m.getProperty(WatchAudio.OPTION))))) {
            boolean recorder = "1".equals(m.getProperty(WatchScript.RECORDER));
            boolean monitorMute = script && mic && (m.containsKey(Action.MUTE.key) || m.containsKey(Action.UNMUTE.key));
            if (!name.matches("[A-Za-z0-9_-]+")) throw new IOException("Invalid macro name");
            String token = WatchAudio.launch(recorder, monitorMute, -1, Miles.enabled(m), Miles.voice(m));
            if (!recorder) {
                // The redirection must finish for the watch to enable its controls.
                // Let an independent helper own the same session after cancellation.
                owner.release();
                sh("CLASSPATH=$(pm path dev.local.macros | cut -d: -f2) setsid nohup app_process /system/bin "
                        + "dev.local.macros.Root linked " + name + " " + token
                        + " >/data/local/tmp/tm-linked.log 2>&1 </dev/null & sleep 0.25");
            }
            System.out.println(recorder ? "Watch Recorder connected" : Miles.voice(m) ? "Miles recording connected" : "Watch connected");
            return;
        }
        if (Miles.enabled(m)) {
            if (!deferSleep || session == null) throw new IOException("Dial from the watch");
            Miles.run(m);
            return;
        }
        stopWatcher(() -> { release(); endSession(); System.out.println("stopped"); Runtime.getRuntime().halt(0); });
        try (TouchGuard block = "1".equals(m.getProperty(TouchGuard.OPTION)) ? new TouchGuard() : null) {
            guard = block;
            replay(name, delay, deferSleep, m, t0);
        }
    }

    private static void replay(String name, int delay, boolean deferSleep, Properties m, long t0) throws Exception {
        String pkg = m.getProperty("pkg"), act = m.getProperty("act");
        double speed = speed(m);
        if (WatchScript.isScript(m)) {
            if (!deferSleep) throw new IOException("Dial the script from the watch");
            try { runScript(m); }
            catch (Exception e) { System.out.println("Watch script stopped: " + e.getMessage()); }
            finally { release(); }
            return;
        }
        boolean watchRun = deferSleep && "1".equals(m.getProperty(WatchAudio.OPTION));
        boolean mic = "1".equals(m.getProperty(WatchAudio.MIC));
        boolean canSwitch = !deferSleep && !m.getProperty("number", "").isEmpty();
        try (Handoff handoff = canSwitch ? new Handoff(name, pkg, mic) : null;
             WatchAudio audio = watchRun ? WatchAudio.start(pkg, android.os.SystemClock.elapsedRealtime(), null, mic, null) : null) {
            if (delay > 0) Thread.sleep(delay * 1000L);
            if (pkg != null) openApp(pkg, act, !"0".equals(m.getProperty("fresh", "1")));
            play(name, speed, false, handoff);
            if (audio != null) audio.awaitIdle();
            boolean switched = handoff != null && handoff.awaitIdle();
            if ("1".equals(m.getProperty("autoclose", "0"))) {
                Thread.sleep(600);
                // Home and kill preserve push messages, unlike force-stop.
                sh("input keyevent KEYCODE_HOME" + (pkg != null ? "; sleep 0.7; am kill " + pkg : ""));
                System.out.println("closed");
            }
            boolean sleep = "1".equals(m.getProperty("screenoff", "0"));
            if (switched) handoff.finish(sleep);
            else if (sleep && deferSleep && session == null) System.out.println("screenoff-pending");
            else if (sleep) {
                Thread.sleep(500);
                sh("input keyevent KEYCODE_SLEEP");
            }
            System.out.println("ran " + name + " in " + (System.currentTimeMillis() - t0) / 1000.0 + " s");
        } catch (Exception e) {
            if (!watchRun && !canSwitch) throw e;
            System.out.println("Macro stopped: " + e.getMessage());
        } finally {
            release();
        }
    }

    // ---------------------------------------------------------------- play
    static TouchGuard guard;
    static volatile boolean down;
    static FileOutputStream touch;

    static void play(String name, double speed) throws Exception { claim(); play(name, speed, true, null); }

    static void play(String name, double speed, boolean watch, Handoff handoff) throws Exception {
        List<long[]> ev = new ArrayList<>();
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(path(name))))) {
            if (in.readInt() != MAGIC) throw new IOException("not a macro file");
            int n = in.readInt();
            for (int i = 0; i < n; i++) ev.add(new long[]{in.readLong(), in.readShort(), in.readShort(), in.readInt()});
        }
        if (touch == null && guard == null) {
            findDevices();
            touch = new FileOutputStream(touchDev);
        }
        if (watch) stopWatcher(() -> { release(); System.out.println("stopped"); Runtime.getRuntime().halt(0); });
        long start = System.nanoTime();
        int i = 0;
        while (i < ev.size()) {
            if (Thread.interrupted()) throw new InterruptedException();
            int j = i;
            while (j < ev.size() && !(ev.get(j)[1] == EV_SYN && ev.get(j)[2] == 0)) j++;
            if (j < ev.size()) j++;                      // include the SYN_REPORT
            if (handoff != null && !down) start += handoff.checkpoint();
            long due = start + (long) (ev.get(i)[0] * 1000 / speed);
            for (long w; (w = due - System.nanoTime()) > 0; ) {
                if (w > 100_000_000 && handoff != null && !down) {
                    Thread.sleep(80);
                    long pause = handoff.checkpoint();
                    due += pause;
                    start += pause;
                } else if (w > 2_000_000) Thread.sleep(w / 1_000_000 - 1);
                else Thread.onSpinWait();
            }
            if (guard != null) {
                guard.packet(ev, i, j);
                i = j;
                continue;
            }
            ByteBuffer bb = ByteBuffer.allocate((j - i) * 24).order(ByteOrder.LITTLE_ENDIAN);
            for (int k = i; k < j; k++) {
                long[] e = ev.get(k);
                bb.putLong(0).putLong(0).putShort((short) e[1]).putShort((short) e[2]).putInt((int) e[3]);
                if (e[1] == EV_KEY && e[2] == BTN_TOUCH) down = e[3] == 1;
            }
            touch.write(bb.array());
            i = j;
        }
        System.out.println("played " + ev.size() + " events");
    }

    /** Lifts the finger if playback is stopped while it is down. */
    static void release() {
        if (guard != null) { guard.cancel(); return; }
        if (!down || touch == null) return;
        try {
            int[][] r = {{EV_ABS, ABS_MT_TRACKING_ID, -1}, {EV_KEY, BTN_TOUCH, 0}, {EV_SYN, 0, 0}};
            ByteBuffer bb = ByteBuffer.allocate(72).order(ByteOrder.LITTLE_ENDIAN);
            for (int[] e : r) bb.putLong(0).putLong(0).putShort((short) e[0]).putShort((short) e[1]).putInt(e[2]);
            touch.write(bb.array());
            down = false;
        } catch (IOException ignored) { }
    }

    /**
     * Makes Call Toggles read the dial codes again. It only answers the Bluetooth app (1002), and it reads them whenever that
     * asks for a code it does not know. This one is never dialled.
     */
    private static void codes() throws Exception {
        String authority = "dev.local.hotspot.shortcuts";
        Object am = Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
        Object holder = Class.forName("android.app.IActivityManager").getMethod("getContentProviderExternal", String.class, int.class, android.os.IBinder.class, String.class)
                .invoke(am, authority, 0, new android.os.Binder(), "codes");
        if (holder == null) throw new IOException("Call Toggles is not there");
        Object provider = holder.getClass().getField("provider").get(holder);
        android.system.Os.setgid(1002);
        android.system.Os.setuid(1002);
        Class.forName("android.content.IContentProvider").getMethod("call", android.content.AttributionSource.class, String.class, String.class, String.class, android.os.Bundle.class)
                .invoke(provider, new android.content.AttributionSource.Builder(1002).setPackageName("com.android.bluetooth").build(), authority, "quick", "99999999", null);
        System.exit(0);
    }

    /** Makes the connected earbuds the headset for calls and recording again. After Assistant that is the watch. */
    private static void headset() throws Exception {
        android.content.Context c = ReplayPower.context();
        android.bluetooth.BluetoothAdapter bt = c.getSystemService(android.bluetooth.BluetoothManager.class).getAdapter();
        new Thread(() -> {
            try {
                java.util.concurrent.CompletableFuture<android.bluetooth.BluetoothProfile> h = new java.util.concurrent.CompletableFuture<>();
                bt.getProfileProxy(c, new android.bluetooth.BluetoothProfile.ServiceListener() {
                    @Override public void onServiceConnected(int kind, android.bluetooth.BluetoothProfile p) { h.complete(p); }
                    @Override public void onServiceDisconnected(int kind) {}
                }, android.bluetooth.BluetoothProfile.HEADSET);
                for (android.bluetooth.BluetoothDevice d : h.get(4, java.util.concurrent.TimeUnit.SECONDS).getConnectedDevices())
                    if (!String.valueOf(d.getName()).startsWith("CMF Watch")) {
                        System.out.println("headset " + android.bluetooth.BluetoothAdapter.class.getMethod("setActiveDevice", android.bluetooth.BluetoothDevice.class, int.class).invoke(bt, d, 1));
                        break;
                    }
            } catch (Exception e) { System.out.println("headset " + e); }
            finally { System.out.flush(); System.exit(0); }
        }).start();
        android.os.Looper.loop();
    }

    public static void main(String[] a) throws Exception {
        if (a.length >= 2 && (a[0].equals("record") || a[0].equals("take"))) record(a[1], a[0].equals("take"));
        else if (a.length >= 2 && (a[0].equals("run") || a[0].equals("linked"))) {
            Properties settings = meta(a[1]);
            boolean defer = a.length > 3 && a[3].equals("defer");
            try (ReplayPower power = new ReplayPower((defer || a[0].equals("linked")) && WatchScript.backgroundRecorder(settings))) {
                if (a[0].equals("linked")) {
                    session = ProfileReset.flag(a[2]);
                    if (!session.exists()) throw new IOException("Watch link closed");
                    try { run(a[1], 0, true, settings); }
                    finally { endSession(); }
                } else run(a[1], a.length > 2 ? Integer.parseInt(a[2]) : 0, defer, settings);
            } catch (Exception e) {
                System.out.println("Macro stopped: " + e.getMessage());
            }
            // Watch audio initializes Android services with their own threads.
            System.out.flush();
            System.exit(0);
        }
        else if (a.length == 1 && a[0].equals("gboard")) gboard();
        else if (a.length == 1 && a[0].equals("codes")) codes();
        else if (a.length == 1 && a[0].equals("headset")) headset();
        else if (a.length >= 2 && a[0].equals("play")) play(a[1], a.length > 2 ? Double.parseDouble(a[2]) : 1.0);
        else { System.err.println("usage: Root record <file> | play <name|file> [speed]"); System.exit(2); }
    }
}
