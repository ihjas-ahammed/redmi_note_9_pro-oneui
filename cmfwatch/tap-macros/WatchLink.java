package dev.local.macros;

import android.bluetooth.*;
import android.content.*;
import android.os.*;
import android.util.Log;
import java.lang.reflect.*;
import java.util.List;
import java.util.concurrent.*;

/**
 * Runs INSIDE reCMF, loaded by native/agent.c. Turns the Dial watchface (faces/dial) by sending today's weather with a
 * made-up numbers, which place the letters, and puts the real weather back at the end. The watch keeps the weather in memory, not in flash.
 * Everything of reCMF is reached by reflection. Bump VERSION when this class changes: an older copy stays loaded until
 * reCMF restarts, and simply stops being asked.
 */
public final class WatchLink {
    static final int VERSION = 13;
    static final String ACTION = "dev.local.macros.WATCH_LINK." + VERSION, OWNER = "dev.local.macros";
    static final int HELLO = 1, SET = 2, STOP = 3, FACES = 4, ADD = 5, PUT = 6, REMOVE = 7, SHOW = 8, READY = 11, TEXT = 13;
    static final int LETTERS = 26, STEPS = 3, WORD = 6; // as in faces/dial/make_assets.py
    private static final long FRAME = 60; // ms. The watch froze on 28 with a heavier face
    private static final double PULL = 15; // how firmly the dial follows the crown, per second

    private static WatchLink current;
    private final Handler calls;
    private final Messenger here;
    private final ExecutorService io = Executors.newSingleThreadExecutor(), files = Executors.newSingleThreadExecutor();
    private final IBinder.DeathRecipient gone = this::stop;
    private final Object lock = new Object();
    private Messenger peer;
    private volatile boolean on;
    private int want; // letters turned since the start, not wrapped
    private int word; // the letters kept, 5 bits each, first one lowest

    /** Called by the agent on reCMF's main thread. */
    public static synchronized void start(Context c) {
        if (current != null) return;
        current = new WatchLink(c);
        Log.w("WatchLink", "loaded " + VERSION);
    }

    private WatchLink(Context c) {
        HandlerThread t = new HandlerThread("watch-link");
        t.start();
        calls = new Handler(t.getLooper(), this::receive);
        here = new Messenger(calls);
        c.registerReceiver(new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                Messenger from = i.getParcelableExtra("peer", Messenger.class);
                if (from == null || !OWNER.equals(getSentFromPackage())) return;
                Message m = Message.obtain(null, READY);
                m.replyTo = here;
                tell(from, m);
            }
        }, new IntentFilter(ACTION), Context.RECEIVER_EXPORTED);
    }

    private static void tell(Messenger to, Message m) { try { if (to != null) to.send(m); } catch (RemoteException ignored) {} }

    private boolean receive(Message m) {
        // Only handed to the checked owner, and only that app may use it.
        String[] names = null;
        try { names = AppHolder.get().getPackageManager().getPackagesForUid(m.sendingUid); } catch (Exception ignored) {}
        if (names == null || !java.util.Arrays.asList(names).contains(OWNER)) return true;
        if (m.what == HELLO) {
            peer = m.replyTo;
            try { peer.getBinder().linkToDeath(gone, 0); } catch (RemoteException e) { return true; }
            synchronized (lock) { want = word = 0; }
            if (!on) { on = true; io.execute(this::run); }
        } else if (m.what == SET) synchronized (lock) { want = m.arg1; word = m.arg2; lock.notifyAll(); }
        else if (m.what == STOP) stop();
        else if (m.what == FACES || m.what == ADD || m.what == PUT || m.what == REMOVE || m.what == SHOW) {
            Messenger to = m.replyTo;
            String file = m.getData().getString("text", "");
            int what = m.what, id = m.arg1, second = m.arg2;
            boolean there = m.arg2 == 1;
            files.execute(() -> {
                Message a = Message.obtain(null, TEXT);
                try {
                    a.getData().putString("text", what == SHOW ? show(id, second) : what == ADD ? put(file, 0, false, second == 1 ? 6 : 5) : what == PUT ? quickly(file, id, there) : what == REMOVE ? remove(id) : faces());
                } catch (Exception e) {
                    Log.w("WatchLink", e);
                    a.getData().putString("text", "failed: " + e.getMessage());
                }
                tell(to, a);
            });
        }
        return true;
    }

    private void stop() { synchronized (lock) { on = false; lock.notifyAll(); } }

    // ---- faces

    private static String faces() throws Exception {
        return value(status("getWatchfaces")) + " | " + value(status("getWatchfaceInstall")) + " | firmware " + value(status("getFirmware"));
    }

    private static List<?> ids() throws Exception {
        Object list = value(status("getWatchfaces"));
        if (list == null) throw new IllegalStateException("The watch has not sent its faces");
        return (List<?>) list.getClass().getMethod("getIds").invoke(list);
    }

    /** A fresh list from the watch: an old one could point at another face. */
    private static List<?> freshIds(Object connection) throws Exception {
        Object before = value(status("getWatchfaces"));
        send(connection, "WATCHFACE_GET", new byte[]{(byte) 0xa5});
        for (int i = 0; i < 8 && value(status("getWatchfaces")) == before; i++) Thread.sleep(100); // an equal list does not show as new
        return ids();
    }

    /** put() with the Bluetooth link at its fast setting for just that long. */
    private static String quickly(String file, int id, boolean unchanged) throws Exception {
        Object connection = connection();
        BluetoothGatt gatt = (BluetoothGatt) field(connection.getClass(), "gatt").get(connection);
        if (gatt != null) gatt.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH);
        try { return put(file, id, unchanged, 5); }
        finally { if (gatt != null) gatt.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_BALANCED); }
    }

    /**
     * Uploads a face over the one with this id, in the same place, or adds it when that is not on the watch. Never touches
     * another face. unchanged: this id already is that picture, so only switch to it. Answers "ok NEWID".
     * reCMF can only replace, but the watch adds a face when the id to replace is 0, and refuses above 6. reCMF sends that id
     * only after the watch's first answer, so it can still be set here. most: how many faces there may be before adding.
     */
    private static String put(String file, int id, boolean unchanged, int most) throws Exception {
        Object connection = connection(), service = service(connection);
        Class<?> k = service.getClass(), cont = type("kotlin.coroutines.Continuation");
        List<?> ids = freshIds(connection);
        int place = id == 0 ? -1 : ids.indexOf(id);
        if (place >= 0 && unchanged) {
            await(done -> k.getMethod("access$selectWatchface", k, int.class, cont).invoke(null, service, place, done));
            return "ok " + id;
        }
        if (place < 0 && ids.size() > most) return "failed: No free place on the watch";
        Field old = field(k, "watchfaceReplaces"), fresh = field(k, "watchfaceNewId");
        Method install = k.getMethod("access$installWatchface", k, android.net.Uri.class, int.class, cont);
        long began = SystemClock.elapsedRealtime();
        int[] now = new int[1];
        await(done -> {
            Object r = install.invoke(null, service, android.net.Uri.fromFile(new java.io.File(file)), Math.max(place, 0), done);
            old.setInt(service, place < 0 ? 0 : id); // by id, whatever reCMF's list says by now
            now[0] = fresh.getInt(service);
            return r;
        });
        for (int i = 0; i < 400; i++) {
            Thread.sleep(300);
            Object state = value(status("getWatchfaceInstall"));
            String name = state == null ? "" : state.getClass().getSimpleName();
            if (name.equals("Done")) {
                Log.w("WatchLink", "face sent in " + (SystemClock.elapsedRealtime() - began) + " ms");
                if (!freshIds(connection).contains(now[0])) return "failed: The watch did not keep it";
                return "ok " + now[0];
            }
            if (!name.isEmpty() && !name.equals("Sending")) return "failed: " + state;
        }
        return "failed: The upload did not finish";
    }

    private static Integer active() throws Exception {
        Object list = value(status("getWatchfaces"));
        return (Integer) list.getClass().getMethod("getActive").invoke(list);
    }

    /**
     * Only switches to a face that is there, found by its id in a fresh list. from: do it only while that face is shown, or 0.
     * Answers "ok ID BEFORE", with the face now shown and the one shown before it, or "gone BEFORE".
     */
    private static String show(int id, int from) throws Exception {
        Object connection = connection(), service = service(connection);
        List<?> ids = freshIds(connection);
        Integer at = active();
        int before = at == null || at < 0 || at >= ids.size() ? 0 : (Integer) ids.get(at), place = id == 0 ? -1 : ids.indexOf(id);
        if (from != 0 && before != from) return "ok " + before + " " + before; // you chose another face meanwhile
        if (place < 0) return "gone " + before;
        if (before != id) {
            Class<?> k = service.getClass();
            await(done -> k.getMethod("access$selectWatchface", k, int.class, type("kotlin.coroutines.Continuation")).invoke(null, service, place, done));
        }
        return "ok " + id + " " + before;
    }

    /**
     * Shows another face before this one is replaced or deleted. On 27 Dec 2026 the watch restarted twice, both times after the
     * face on its screen had been replaced for the second time since its last start.
     */
    private static void offScreen(Object connection, Object service, int id) throws Exception {
        Object list = value(status("getWatchfaces"));
        Integer shown = (Integer) list.getClass().getMethod("getActive").invoke(list);
        List<?> ids = ids();
        int place = ids.indexOf(id);
        if (shown != null && shown != place) return;
        if (ids.size() < 2) throw new IllegalStateException("It is the only face");
        int other = place == 0 ? 1 : place - 1;
        Class<?> k = service.getClass();
        await(done -> k.getMethod("access$selectWatchface", k, int.class, type("kotlin.coroutines.Continuation")).invoke(null, service, other, done));
        for (int i = 0; i < 30; i++) {
            Thread.sleep(100);
            list = value(status("getWatchfaces"));
            shown = (Integer) list.getClass().getMethod("getActive").invoke(list);
            if (shown != null && shown != ids().indexOf(id)) { Thread.sleep(1500); return; } // time to draw it
        }
        throw new IllegalStateException("The watch did not switch faces");
    }

    /**
     * The watch's own delete, for exactly this id, as when a face is deleted on the watch. It is only taken right after the
     * message that starts a transfer ("last state" in its log), and nothing stays open after it.
     */
    private static String remove(int id) throws Exception {
        Object connection = connection();
        List<?> ids = freshIds(connection);
        if (id == 0 || !ids.contains(id)) return "ok 0";
        if (ids.size() < 2) return "failed: It is the only face";
        Object service = service(connection);
        if (field(service.getClass(), "sendingWatchface").get(service) != null) return "failed: Another face is being sent";
        offScreen(connection, service, id);
        byte[] p = java.nio.ByteBuffer.allocate(13).order(java.nio.ByteOrder.LITTLE_ENDIAN).put((byte) 1).putInt(id).putInt(0).putInt(0).array();
        Class<?> commands = type("dev.recmf.protocol.CmfCommand");
        Object start = commands.getField("DATA_TRANSFER_WATCHFACE_INIT_1_REQUEST").get(null), which = commands.getField("DATA_TRANSFER_WATCHFACE_INIT_2_ALT_REQUEST").get(null);
        Method send = connection.getClass().getMethod("sendOnDataChannel", commands, byte[].class, type("kotlin.coroutines.Continuation"));
        await(done -> send.invoke(connection, start, new byte[]{(byte) 0xa5}, done));
        Thread.sleep(500);
        await(done -> send.invoke(connection, which, p, done));
        Thread.sleep(1500);
        return freshIds(connection).contains(id) ? "failed: The watch kept it" : "ok 0";
    }

    // ---- turning the dial

    /** The step nearest to a dial position, counted from the start and not wrapped. */
    static int step(double pos) { return (int) Math.round(pos * STEPS); }

    /** Letter n of a packed word: 0 for none, 1 to 26. */
    static int letter(int word, int n) { return word >> 5 * n & 31; }
    static int length(int word) { int n = 0; while (n < WORD && letter(word, n) != 0) n++; return n; }

    /** Puts a dial position and word into the weather, as faces/dial/make_assets.py lists it. The letter at the top is shown after the word. */
    static void fill(byte[] p, int step, int word) {
        int top = Math.floorMod(Math.floorDiv(step, STEPS), LETTERS), n = length(word);
        int near = Math.floorMod(Math.floorDiv(2 * step + STEPS, 2 * STEPS), LETTERS);
        if (n < WORD) word |= near + 1 << 5 * n;
        p[0] = (byte) (54 + letter(word, 0));
        p[1] = (byte) (100 + 52 + LETTERS * Math.floorMod(step, STEPS) + top);
        p[2] = (byte) (100 + letter(word, 2));
        p[3] = (byte) (100 + letter(word, 3));
        int air = letter(word, 4);
        while (air % 28 != letter(word, 5)) air += 27; // one number for two letters
        p[5] = (byte) (air >> 8);
        p[6] = (byte) air;
        p[7] = (byte) letter(word, 1);
    }

    private void run() {
        Fast fast = null;
        try {
            Object connection = connection(), service = service(connection);
            BluetoothGatt gatt = (BluetoothGatt) field(connection.getClass(), "gatt").get(connection);
            fast = new Fast(connection, gatt);
            byte[] p = base(service);
            double at = 0, speed = 0;
            int shown = Integer.MIN_VALUE, written = -1, kept;
            boolean resting = false;    // the last thing sent was a rest
            boolean leaving = false;
            long last = 0, slowest = 0, began = 0;
            int frames = 0;
            while (true) {
                int goal;
                synchronized (lock) {
                    while (on && resting && want == at && word == written) lock.wait();
                    if (!on && !leaving) { leaving = true; word = 0; want = (int) Math.round(at / LETTERS) * LETTERS; } // back to A, then stop
                    goal = want;
                    kept = word;
                }
                if (leaving && resting && at == goal && kept == written) break;
                long now = SystemClock.elapsedRealtime();
                if (resting || last == 0) { last = now - FRAME; began = now; frames = 0; slowest = 0; }
                double dt = Math.min(0.1, (now - last) / 1000.0), off = at - goal, push = (speed + PULL * off) * dt, fade = Math.exp(-PULL * dt);
                slowest = Math.max(slowest, now - last);
                last = now;
                at = goal + (off + push) * fade;
                speed = (speed - PULL * push) * fade;
                resting = Math.abs(at - goal) < 0.012 && Math.abs(speed) < 0.15;
                if (resting) { at = goal; speed = 0; }
                int next = step(at);
                if (next != shown || kept != written) {
                    fill(p, next, kept);
                    if (!fast.send(p)) send(connection, "WEATHER_SET_1", p.clone());
                    shown = next;
                    written = kept;
                    frames++;
                }
                if (resting) Log.w("WatchLink", frames + " pictures in " + (SystemClock.elapsedRealtime() - began) + " ms, longest gap " + slowest + (fast.ready ? "" : ", slow way"));
                long wait = last + FRAME - SystemClock.elapsedRealtime();
                if (wait > 0) Thread.sleep(wait);
            }
            restore(service);
        } catch (Exception e) {
            Log.w("WatchLink", "stopped", e);
            Message m = Message.obtain(null, TEXT);
            m.getData().putString("text", "failed");
            tell(peer, m);
        } finally {
            on = false;
            if (fast != null) fast.close();
        }
    }

    /**
     * A second GATT client on the same link, so our writes never make one of reCMF's own fail, and need no answer from the
     * watch. The frames still come from reCMF's encoder, which holds the session key.
     */
    private static final class Fast extends BluetoothGattCallback {
        private final Object codec, command;
        private final Method encode;
        private final BluetoothGattCharacteristic like;
        private final BluetoothGatt gatt;
        private final Semaphore free = new Semaphore(1);
        private BluetoothGattCharacteristic out;
        private int type, bad;
        volatile boolean ready;

        Fast(Object connection, BluetoothGatt theirs) throws Exception {
            codec = field(connection.getClass(), "commandCodec").get(connection);
            like = (BluetoothGattCharacteristic) field(connection.getClass(), "commandWrite").get(connection);
            Class<?> commands = type("dev.recmf.protocol.CmfCommand");
            command = commands.getField("WEATHER_SET_1").get(null);
            encode = codec.getClass().getMethod("encode", commands, byte[].class);
            gatt = theirs.getDevice().connectGatt(AppHolder.get(), false, this, BluetoothDevice.TRANSPORT_LE);
        }
        @Override public void onConnectionStateChange(BluetoothGatt g, int status, int state) {
            if (state == BluetoothProfile.STATE_CONNECTED) {
                g.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH);
                g.discoverServices();
            } else { ready = false; free.release(); }
        }
        @Override public void onServicesDiscovered(BluetoothGatt g, int status) {
            BluetoothGattService s = g.getService(like.getService().getUuid());
            out = s == null ? null : s.getCharacteristic(like.getUuid());
            if (out == null) return;
            boolean silent = (out.getProperties() & BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0;
            type = silent ? BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE : BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT;
            ready = true;
            Log.w("WatchLink", "own channel ready, " + (silent ? "no answers needed" : "with answers"));
        }
        @Override public void onCharacteristicWrite(BluetoothGatt g, BluetoothGattCharacteristic c, int status) {
            if (status != BluetoothGatt.GATT_SUCCESS && ++bad >= 3) { ready = false; Log.w("WatchLink", "own channel refused, " + status); }
            if (free.availablePermits() == 0) free.release();
        }
        /** False: not possible this way now. */
        boolean send(byte[] payload) throws Exception {
            if (!ready) return false;
            for (Object frame : (List<?>) encode.invoke(codec, command, payload)) {
                if (!free.tryAcquire(400, TimeUnit.MILLISECONDS)) { free.drainPermits(); ready = false; Log.w("WatchLink", "own channel stuck"); return false; }
                if (gatt.writeCharacteristic(out, (byte[]) frame, type) != BluetoothStatusCodes.SUCCESS) { free.release(); return false; }
            }
            return true;
        }
        void close() {
            ready = false;
            try { gatt.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_BALANCED); } catch (Exception ignored) {}
            try { gatt.close(); } catch (Exception ignored) {} // reCMF's own client keeps the link up
        }
    }

    /** The real weather reCMF has now, so only the one number differs; or an empty one. */
    private static byte[] base(Object service) {
        try {
            Object s = field(service.getClass(), "weatherSnapshot").get(service);
            if (s != null) {
                Class<?> w = type("dev.recmf.protocol.CmfWeather"), k = s.getClass();
                return (byte[]) w.getMethod("payload", type("dev.recmf.protocol.WeatherDay"), List.class, List.class, String.class, List.class)
                        .invoke(w.getField("INSTANCE").get(null), k.getMethod("getToday").invoke(s), k.getMethod("getForecast").invoke(s),
                                k.getMethod("getHourly").invoke(s), "Dial", k.getMethod("getSun").invoke(s));
            }
        } catch (Exception e) { Log.w("WatchLink", "no real weather: " + e); }
        byte[] b = new byte[199]; // 7 days of 9 bytes, 24 hours of 2, name of 32, 7 sun times of 8
        for (int d = 0; d < 7; d++) for (int i = 1; i <= 3; i++) b[d * 9 + i] = 100;
        for (int h = 0; h < 24; h++) b[63 + h * 2] = 100;
        byte[] name = "Dial".getBytes(); // the watch shows no temperature without a place
        System.arraycopy(name, 0, b, 111, name.length);
        return b;
    }

    private static void restore(Object service) throws Exception {
        Class<?> k = service.getClass();
        k.getMethod("access$setWeatherSentSnapshot$p", k, type("dev.recmf.weather.WeatherSnapshot")).invoke(null, service, null);
        await(done -> k.getMethod("access$sendWeather", k, type("kotlin.coroutines.Continuation")).invoke(null, service, done));
        Log.w("WatchLink", "real weather sent");
    }

    // ---- reCMF by reflection

    private static Class<?> type(String name) throws Exception { return Class.forName(name); }
    private static Field field(Class<?> k, String name) throws Exception { Field f = k.getDeclaredField(name); f.setAccessible(true); return f; }
    private static Object status(String getter) throws Exception {
        Class<?> s = type("dev.recmf.service.WatchStatus");
        return s.getMethod(getter).invoke(s.getField("INSTANCE").get(null));
    }
    private static Object value(Object flow) throws Exception { return type("kotlinx.coroutines.flow.StateFlow").getMethod("getValue").invoke(flow); }

    private static Object connection() throws Exception {
        Object c = field(type("qr.QR"), "conn").get(null);
        if (c == null) throw new IllegalStateException("not connected");
        return c;
    }
    /** The service is held by the callback it gave to the connection. */
    private static Object service(Object connection) throws Exception {
        Object callback = field(connection.getClass(), "onAuthKeyNegotiated").get(connection);
        for (Field f : callback.getClass().getDeclaredFields()) if (f.getType().getName().equals("dev.recmf.service.WatchService")) {
            f.setAccessible(true);
            return f.get(callback);
        }
        throw new IllegalStateException("no service");
    }

    private interface Call { Object run(Object done) throws Exception; }

    /** Runs one Kotlin suspend function and waits for it. */
    private static void await(Call call) throws Exception {
        Class<?> cont = type("kotlin.coroutines.Continuation");
        Object context = type("kotlin.coroutines.EmptyCoroutineContext").getField("INSTANCE").get(null);
        CompletableFuture<Boolean> done = new CompletableFuture<>();
        Object k = Proxy.newProxyInstance(cont.getClassLoader(), new Class<?>[]{cont}, (p, m, a) -> {
            switch (m.getName()) {
                case "getContext": return context;
                case "resumeWith": done.complete(true); return null;
                case "hashCode": return System.identityHashCode(p);
                case "equals": return p == a[0];
                case "toString": return "WatchLink";
            }
            return null;
        });
        Object now = call.run(k);
        if (now == null || !now.toString().equals("COROUTINE_SUSPENDED")) return;
        done.get(15, TimeUnit.SECONDS);
    }

    private static void send(Object connection, String command, byte[] payload) throws Exception {
        Class<?> commands = type("dev.recmf.protocol.CmfCommand");
        Object which = commands.getField(command).get(null);
        Method send = connection.getClass().getMethod("send", commands, byte[].class, type("kotlin.coroutines.Continuation"));
        await(done -> send.invoke(connection, which, payload, done));
    }

    private static final class AppHolder {
        static Context get() throws Exception { return (Context) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null); }
    }
}
