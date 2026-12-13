package dev.local.macros;

import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import android.os.SystemClock;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** A phone replay remains the sole injector. A matching watch dial holds the
 * redirection open and waits on a private root-to-root socket for its result. */
final class Handoff implements AutoCloseable {
    private static String address(String name) {
        return "dev.local.macros.audio." + java.util.UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    static File request(String name) { return new File(Root.DIR + name + ".switch"); }

    static void join(String name) throws Exception {
        try (LocalSocket socket = new LocalSocket()) {
            long until = SystemClock.elapsedRealtime() + 6000;
            while (true) {
                try {
                    socket.connect(new LocalSocketAddress(address(name)));
                    break;
                } catch (IOException e) {
                    if (SystemClock.elapsedRealtime() >= until) throw new IOException("Phone replay has ended");
                    Thread.sleep(150);
                }
            }
            if (socket.getPeerCredentials().getUid() != 0) throw new IOException("Invalid replay owner");
            socket.setSoTimeout(45000);
            InputStream in = socket.getInputStream();
            while (true) {
                int result = in.read();
                if (result != 2) {
                    if (result == 1) System.out.println("screenoff-pending");
                    return;
                }
                System.out.println();
                if (System.out.checkError()) return;
            }
        }
    }

    private final String pkg;
    private final boolean mic;
    private final File request;
    private final LocalServerSocket server;
    private final CountDownLatch connected = new CountDownLatch(1);
    private volatile LocalSocket peer;
    private long joinedAt;
    private WatchAudio audio;

    Handoff(String name, String pkg, boolean mic) throws IOException {
        this.pkg = pkg;
        this.mic = mic;
        request = request(name);
        server = new LocalServerSocket(address(name));
        Thread accept = new Thread(() -> {
            try {
                while (true) {
                    LocalSocket socket = server.accept();
                    if (socket.getPeerCredentials().getUid() == 0 && request.exists()) {
                        peer = socket;
                        joinedAt = SystemClock.elapsedRealtime();
                        connected.countDown();
                        return;
                    }
                    socket.close();
                }
            } catch (IOException ignored) { /* server closed with the replay */ }
        }, "watch-handoff");
        accept.setDaemon(true);
        accept.start();
    }

    // Called between complete gestures. Exclude time spent dialing from the replay clock.
    long checkpoint() throws Exception {
        if (audio != null || !request.exists()) return 0;
        long before = System.nanoTime();
        if (!connected.await(45, TimeUnit.SECONDS)) throw new IOException("Watch dial timed out");
        if (mic) {
            Root.session = ProfileReset.flag(WatchAudio.launch(false, false, -1));
            peer.getOutputStream().write(3); // release pending dial, keep local VoIP
        }
        audio = WatchAudio.start(pkg, joinedAt, mic ? null : peer.getOutputStream(), mic, null);
        request.delete();
        return System.nanoTime() - before;
    }

    boolean awaitIdle() throws Exception {
        checkpoint();
        if (audio == null) return false;
        audio.awaitIdle();
        return !mic;
    }

    void finish(boolean sleep) throws IOException {
        if (peer != null) peer.getOutputStream().write(sleep ? 1 : 0);
    }

    @Override public void close() throws IOException {
        if (audio != null) audio.close();
        if (mic) Root.endSession();
        server.close();
        if (peer != null) peer.close();
    }
}
