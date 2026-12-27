package dev.local.macros;

import android.content.Context;
import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import java.io.*;

/** One line out, one line back, between this app and a helper that runs as root. The helper exits with the app. */
final class HelperLink {
    interface Handler { String handle(String line) throws Exception; }

    private final Context c;
    private final String helper, name, args;
    private LocalSocket socket;
    private BufferedReader in;
    private Writer out;

    HelperLink(Context c, Class<?> helper, String name, String args) {
        this.c = c;
        this.helper = helper.getName();
        this.name = name;
        this.args = args;
    }

    /** Never on the main thread. Starts the helper when needed. */
    String ask(String command) throws Exception {
        boolean fresh = socket == null;
        try { return exchange(command); }
        catch (IOException e) { // right after a restart this can still meet the last session's helper
            close();
            if (!fresh) throw e;
            Thread.sleep(700);
            return exchange(command);
        }
    }

    private String exchange(String command) throws Exception {
        if (socket == null) connect();
        out.write(command + "\n");
        out.flush();
        String reply = in.readLine();
        if (reply == null) throw new IOException("helper closed");
        return reply;
    }

    private void connect() throws Exception {
        AdbShell.run("CLASSPATH=" + c.getPackageCodePath() + " setsid nohup app_process /system/bin " + helper + " "
                + android.os.Process.myUid() + " " + args + " >/data/local/tmp/" + name + ".log 2>&1 </dev/null & sleep 0.3");
        for (int i = 0; ; i++) {
            LocalSocket s = new LocalSocket();
            try {
                s.connect(new LocalSocketAddress(name));
                socket = s;
                break;
            } catch (IOException e) {
                s.close();
                if (i == 100) throw e;
                Thread.sleep(50);
            }
        }
        socket.setSoTimeout(25000);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
        out = new OutputStreamWriter(socket.getOutputStream(), "UTF-8");
    }

    void close() {
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
        socket = null;
    }

    /** The helper's side: serves this one app until it closes the connection. */
    static void serve(String name, int owner, Runnable connected, Handler handler) throws Exception {
        try (LocalServerSocket server = new LocalServerSocket(name)) {
            Thread watchdog = new Thread(() -> { // give up if nobody connects
                try { Thread.sleep(15000); System.exit(1); } catch (InterruptedException ignored) {}
            });
            watchdog.setDaemon(true);
            watchdog.start();
            LocalSocket client;
            while (true) {
                client = server.accept();
                if (client.getPeerCredentials().getUid() == owner) break;
                client.close();
            }
            watchdog.interrupt();
            connected.run();
            BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream(), "UTF-8"));
            Writer out = new BufferedWriter(new OutputStreamWriter(client.getOutputStream(), "UTF-8"));
            for (String line; (line = in.readLine()) != null && !line.equals("quit"); ) {
                out.write(handler.handle(line) + "\n");
                out.flush();
            }
        }
    }
}
