package dev.local.macros;

import android.os.SystemClock;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.MotionEvent;
import java.io.*;
import java.lang.reflect.Method;
import java.nio.*;
import java.util.List;

/** Grab only the physical panel. The kernel releases it when this process exits.
 * Guarded taps go through Android so the grab never eats the replay itself. */
final class TouchGuard implements AutoCloseable {
    static final String OPTION = "blocktaps";
    private final FileInputStream panel;
    private final Object manager;
    private final Method inject;
    private int x = -1, y = -1;
    private long start;
    private boolean pressed;
    private volatile boolean closed;

    TouchGuard() throws Exception {
        Root.findDevices();
        Class<?> global = Class.forName("android.hardware.input.InputManagerGlobal");
        manager = global.getMethod("getInstance").invoke(null);
        inject = global.getMethod("injectInputEvent", InputEvent.class, int.class);
        panel = new FileInputStream(Root.touchDev);
        try {
            // EVIOCGRAB takes any non-null pointer as acquire. Close releases.
            android.system.Os.class.getMethod("ioctlInt", FileDescriptor.class, int.class)
                    .invoke(null, panel.getFD(), 0x40044590);
            for (String dev : Root.keyDevs) watchKeys(dev);
        } catch (Exception e) {
            close();
            throw new IOException("Touch blocking is unavailable", e);
        }
    }

    private void watchKeys(String dev) {
        Thread watcher = new Thread(() -> {
            try (DataInputStream in = new DataInputStream(new FileInputStream(dev))) {
                byte[] b = new byte[24];
                ByteBuffer packet = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
                while (!closed) {
                    in.readFully(b);
                    if (closed || packet.getShort(16) != Root.EV_KEY || packet.getInt(20) != 1) continue;
                    int key = packet.getShort(18);
                    if (key == Root.KEY_VOLUMEDOWN || key == 116) {
                        Root.endSession();
                        close();
                        System.out.println("Stopped by hardware key");
                        Runtime.getRuntime().halt(0);
                    }
                }
            } catch (IOException ignored) {}
        }, "macro-stop-key");
        watcher.setDaemon(true);
        watcher.start();
    }
    void packet(List<long[]> ev, int from, int end) throws Exception {
        boolean contact = pressed;
        for (int k=from; k<end; k++) {
            long[] e = ev.get(k);
            if (e[1] == Root.EV_ABS) {
                if (e[2] == 47 && e[3] != 0) throw new IOException("Touch blocking supports single-finger gestures");
                if (e[2] == 53) x = (int)e[3];
                if (e[2] == 54) y = (int)e[3];
            }
            if (e[1] == Root.EV_KEY && e[2] == Root.BTN_TOUCH) contact = e[3] == 1;
        }
        if (!pressed && !contact) return;
        if (x < 0 || y < 0) throw new IOException("Missing touch coordinates");
        if (!pressed) start = SystemClock.uptimeMillis();
        send(!pressed ? MotionEvent.ACTION_DOWN : contact ? MotionEvent.ACTION_MOVE : MotionEvent.ACTION_UP);
        pressed = contact;
    }

    private void send(int action) throws Exception {
        MotionEvent event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, x, y, 0);
        try {
            event.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            if (!(boolean)inject.invoke(manager,event,0)) throw new IOException("Touch replay rejected");
        } finally { event.recycle(); }
    }

    void cancel() {
        if (!pressed) return;
        try { send(MotionEvent.ACTION_CANCEL); } catch (Exception ignored) {}
        pressed = false;
    }

    @Override public synchronized void close() throws IOException {
        if (closed) return;
        closed = true;
        cancel();
        panel.close();
    }
}
