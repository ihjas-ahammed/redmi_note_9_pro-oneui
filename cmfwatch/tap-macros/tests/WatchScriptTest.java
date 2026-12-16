package dev.local.macros;

import java.io.*;
import java.util.*;
import static dev.local.macros.WatchScript.Action.*;

/** Host-only checks. No phone, audio hardware or touch device needed. */
public final class WatchScriptTest {
    static void check(boolean result) {
        if (!result) throw new AssertionError();
    }

    static void mappings() throws Exception {
        Properties recorder = new Properties();
        recorder.setProperty("number", "45");
        recorder.setProperty(WatchScript.KIND, "1");
        check(!WatchScript.backgroundRecorder(recorder));
        recorder.setProperty(WatchScript.RECORDER, "1");
        check(WatchScript.backgroundRecorder(recorder));
        check(WatchScript.launchCommand(true, -1, false).equals(
                "am start-foreground-service --user 0 -n dev.local.watchrecorder/.Recording"));
        check(WatchScript.launchCommand(false, -1, false).endsWith("dev.local.macros/.LinkStart"));
        Properties playback = new Properties();
        playback.setProperty("number", "450");
        check(WatchScript.playbackSlot(playback) == -1);
        playback.setProperty(WatchScript.PLAYBACK, "1");
        for (int i = 0; i < 10; i++) {
            playback.setProperty("number", "45" + i);
            check(WatchScript.playbackSlot(playback) == i);
            check(!WatchScript.backgroundRecorder(playback));
            check(WatchScript.launchCommand(true, i, false).endsWith("dev.local.watchrecorder/.Playback"));
        }
        for (String code : new String[]{"45", "449", "460", "4500", "45_", ""}) {
            playback.setProperty("number", code);
            check(WatchScript.playbackSlot(playback) == -1);
        }
        Properties settings = new Properties();
        check(!WatchScript.isScript(settings));
        settings.setProperty(WatchScript.KIND, "1");
        settings.setProperty("number", "87");
        for (WatchScript.Action a : values()) settings.setProperty(a.key, "record_" + a.name());
        StringWriter data = new StringWriter();
        settings.store(data, null);
        // The existing Call Toggles lookup uses an exact match on this line.
        check(Arrays.asList(data.toString().split("\\R")).contains("number=87"));
        Properties loaded = new Properties();
        loaded.load(new StringReader(data.toString()));
        check(WatchScript.isScript(loaded));
        for (WatchScript.Action a : values()) {
            check(WatchScript.recording(loaded, a).equals("record_" + a.name()));
            check(WatchScript.uses(loaded, "record_" + a.name()));
        }
        check(!WatchScript.uses(loaded, "missing"));
        for (String s : new String[]{"", "1", "2", "3", "4", "5", "6", "00", "001", "00087", "123456789", "-2"})
            check(!WatchScript.validCode(s));
        for (String s : new String[]{"7", "87", "01", "12345678"}) check(WatchScript.validCode(s));
    }

    static void controls() {
        Properties p = new Properties();
        WatchScript s = new WatchScript(p);
        check(s.sample(1, 1, true, 7) == 0 && s.poll() == null);
        s.arm();
        check(s.sample(2, 5, false, 7) == 0 && s.poll() == null);
        check(s.sample(3, 6, false, 7) == 0); // linking off, both stream indices move
        check(s.poll() == UP && s.poll() == null);
        s.sample(3, 6, false, 9);
        check(s.poll() == null);
        s.sample(3, 4, true, 9);
        check(s.poll() == DOWN && s.poll() == MUTE);
        s.sample(3, 4, false, 9);
        check(s.poll() == UNMUTE && s.poll() == null);
        s.muteTap(true);
        s.sample(3, 4, true, 9);
        s.muteTap(false);
        check(s.poll() == null);
        s.sample(3, -1, true, 9);
        check(s.poll() == null); // SCO index unavailable
        s.sample(4, -1, true, 9);
        check(s.poll() == UP);
        s.sample(3, -1, true, 9);
        s.end();
        s.end();
        check(s.ended() && s.poll() == null);
        check(s.sample(5, 2, false, 9) == 0 && s.poll() == null);

        p.setProperty(WatchScript.LINK_VOLUME, "1");
        s = new WatchScript(p);
        s.arm();
        check(s.sample(3, -1, true, 5) == 0);
        check(s.sample(4, -1, true, 5) == 1);
        check(s.sample(4, -1, true, 6) == 0);
        check(s.sample(3, -1, true, 6) == -1);
        check(s.sample(2, -1, true, 5) == 0); // Android already adjusted media
        check(s.poll() == UP && s.poll() == DOWN && s.poll() == DOWN && s.poll() == null);
    }

    static void contact(long t, int x) {
        Root.events.add(new long[]{t, 3, 53, x});
        Root.events.add(new long[]{t, 1, Root.BTN_TOUCH, 1});
        Root.events.add(new long[]{t, 0, 0, 0});
        Root.events.add(new long[]{t + 100, 1, Root.BTN_TOUCH, 0});
        Root.events.add(new long[]{t + 100, 0, 0, 0});
    }

    static void record(boolean byKey, int x) throws Exception {
        File file = File.createTempFile("group-take", ".mac");
        File sink = File.createTempFile("synthetic-touch", ".raw");
        try {
            Root.outFile = file.getAbsolutePath();
            Root.saved = false;
            Root.events.clear();
            contact(100, x);
            if (!byKey) contact(900, 99); // Stop & save
            Root.save(byKey);
            try (DataInputStream in = new DataInputStream(new FileInputStream(file))) {
                check(in.readInt() == Root.MAGIC && in.readInt() == 5);
                check(in.readLong() == 0 && in.readShort() == 3 && in.readShort() == 53 && in.readInt() == x);
            }
            try (FileOutputStream out = new FileOutputStream(sink)) {
                Root.touch = out;
                Root.play(file.getAbsolutePath(), 1, false, null);
                check(!Root.down && sink.length() == 5 * 24);
                Root.down = true;
                Root.release();
                Root.release();
                check(!Root.down && sink.length() == 8 * 24);
            }
        } finally {
            Root.touch = null;
            file.delete();
            sink.delete();
        }
    }

    static void watchMute() {
        dev.local.watchrecorder.Mute m = new dev.local.watchrecorder.Mute();
        byte[] frame = new byte[1600]; // 50 ms of mono 16-bit 16 kHz audio
        for (int i=0; i<4; i++) check(m.accept(frame,frame.length) && !m.paused());
        check(!m.accept(frame,frame.length) && m.paused());
        check(!m.accept(frame,frame.length) && m.paused());
        frame[1599]=1;
        check(!m.accept(frame,100) && m.paused());
        check(m.accept(frame,frame.length) && !m.paused());
    }

    public static void main(String[] args) throws Exception {
        watchMute();
        mappings();
        controls();
        check(Root.parseFocus("mCurrentFocus=Window{567 u0 com.example/.Main}").equals("com.example"));
        check(Root.parseFocus("mCurrentFocus=null").isEmpty());
        record(false, 44);
        record(true, 55);
        System.out.println("Watch script tests passed");
    }
}
