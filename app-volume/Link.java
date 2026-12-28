package dev.local.appvolume;

import android.content.Context;
import android.net.*;
import android.util.Log;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Our end of Helper, which it starts when needed. Not on the main thread. */
final class Link {
    static final class App {
        final int uid;
        final boolean playing;
        int volume;
        App(int uid, int volume, boolean playing) { this.uid = uid; this.volume = volume; this.playing = playing; }
    }
    private final Context c;
    private LocalSocket socket;
    private BufferedReader in;
    private Writer out;

    Link(Context c) { this.c = c; }

    private boolean open() {
        LocalSocket s = new LocalSocket();
        try {
            s.connect(new LocalSocketAddress(Helper.SOCKET));
            if (s.getPeerCredentials().getUid() != 0) throw new IOException("not ours");
            s.setSoTimeout(2000);
            in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            out = new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8);
            socket = s;
            return true;
        } catch (IOException e) {
            try { s.close(); } catch (IOException ignored) {}
            return false;
        }
    }

    /** True when the helper was started new, so that saved volumes have to be set again. */
    boolean connect() throws IOException {
        if (socket != null || open()) return false;
        AdbShell.run("CLASSPATH=" + c.getApplicationInfo().sourceDir + " setsid app_process /system/bin --nice-name=appvolume-helper "
                + Helper.class.getName() + " " + android.os.Process.myUid() + " >/dev/null 2>&1 </dev/null & sleep 0.4"); // or it goes with this shell
        for (int i = 0; i < 40; i++) {
            try { Thread.sleep(75); } catch (InterruptedException e) { break; }
            if (open()) return true;
        }
        throw new IOException("the helper did not start");
    }

    boolean isOpen() { return socket != null; }

    void close() {
        if (socket != null) try { socket.close(); } catch (IOException ignored) {}
        socket = null;
    }

    List<App> list() throws IOException {
        List<App> all = new ArrayList<>();
        out.write("list\n");
        out.flush();
        for (String line; !".".equals(line = in.readLine()); ) {
            if (line == null) throw new IOException("the helper is gone");
            String[] w = line.split(" ");
            all.add(new App(Integer.parseInt(w[0]), Integer.parseInt(w[1]), w[2].equals("1")));
        }
        return all;
    }

    void set(int uid, int volume) throws IOException {
        out.write("set " + uid + " " + volume + "\n");
        out.flush();
    }
}
