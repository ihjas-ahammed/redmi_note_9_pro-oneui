package dev.local.macros;

import java.io.*;
import java.nio.*;
import java.util.*;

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

    static void record(String file) throws Exception {
        outFile = file;
        findDevices();
        System.out.println("recording " + touchDev + ", stop with Volume Down or touch /data/local/tmp/macro.stop");
        reader(touchDev, false);
        for (String k : keyDevs) reader(k, true);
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
        // Leading packets are the tail of the "Record" tap. A stop by SIGTERM (app button) ends with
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
        sh((fresh ? "am force-stop " + pkg + "; " : "") + "am start -n " + pkg + "/" + act);
        for (int i = 0; i < 40; i++) {
            if (sh("dumpsys window | grep -m1 mCurrentFocus").contains(pkg)) break;
            Thread.sleep(300);
        }
        Thread.sleep(1500);
    }

    /** run <name> [delaySeconds]: [delay], open the app, play at the saved speed, then optionally close the app. */
    static void run(String name, int delay, boolean deferSleep) throws Exception {
        Properties m = meta(name);
        String pkg = m.getProperty("pkg"), act = m.getProperty("act");
        double speed = 1.0;
        try { speed = Double.parseDouble(m.getProperty("speed", "1")); } catch (NumberFormatException ignored) { }
        long t0 = System.currentTimeMillis();
        if (deferSleep && Handoff.request(name).exists()) {
            // A local run is waiting for this code. Do not repeat its gestures.
            try { Handoff.join(name); }
            catch (IOException e) { System.out.println("Watch audio: " + e.getMessage()); }
            return;
        }
        stopWatcher(() -> { release(); System.out.println("stopped"); Runtime.getRuntime().halt(0); });
        boolean watchRun = deferSleep && "1".equals(m.getProperty(WatchAudio.OPTION));
        boolean canSwitch = !deferSleep && !m.getProperty("number", "").isEmpty();
        try (Handoff handoff = canSwitch ? new Handoff(name, pkg) : null;
             WatchAudio audio = watchRun ? WatchAudio.start(pkg, android.os.SystemClock.elapsedRealtime(), null) : null) {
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
            else if (sleep && deferSleep) System.out.println("screenoff-pending");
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
    static volatile boolean down;
    static FileOutputStream touch;

    static void play(String name, double speed) throws Exception { play(name, speed, true, null); }

    static void play(String name, double speed, boolean watch, Handoff handoff) throws Exception {
        List<long[]> ev = new ArrayList<>();
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(path(name))))) {
            if (in.readInt() != MAGIC) throw new IOException("not a macro file");
            int n = in.readInt();
            for (int i = 0; i < n; i++) ev.add(new long[]{in.readLong(), in.readShort(), in.readShort(), in.readInt()});
        }
        findDevices();
        touch = new FileOutputStream(touchDev);
        if (watch) stopWatcher(() -> { release(); System.out.println("stopped"); Runtime.getRuntime().halt(0); });
        long start = System.nanoTime();
        int i = 0;
        while (i < ev.size()) {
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
        if (!down || touch == null) return;
        try {
            int[][] r = {{EV_ABS, ABS_MT_TRACKING_ID, -1}, {EV_KEY, BTN_TOUCH, 0}, {EV_SYN, 0, 0}};
            ByteBuffer bb = ByteBuffer.allocate(72).order(ByteOrder.LITTLE_ENDIAN);
            for (int[] e : r) bb.putLong(0).putLong(0).putShort((short) e[0]).putShort((short) e[1]).putInt(e[2]);
            touch.write(bb.array());
        } catch (IOException ignored) { }
    }

    public static void main(String[] a) throws Exception {
        if (a.length >= 2 && a[0].equals("record")) record(a[1]);
        else if (a.length >= 2 && a[0].equals("run")) {
            run(a[1], a.length > 2 ? Integer.parseInt(a[2]) : 0, a.length > 3 && a[3].equals("defer"));
            // Watch audio initializes Android services with their own threads.
            System.out.flush();
            System.exit(0);
        }
        else if (a.length >= 2 && a[0].equals("play")) play(a[1], a.length > 2 ? Double.parseDouble(a[2]) : 1.0);
        else { System.err.println("usage: Root record <file> | play <name|file> [speed]"); System.exit(2); }
    }
}
