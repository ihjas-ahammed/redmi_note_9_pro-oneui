package qr;

import android.bluetooth.*;
import android.content.*;
import android.os.*;
import android.util.Log;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.UUID;
import java.util.concurrent.*;

/** One explicitly requested diagnostic stream on the authenticated reCMF link. */
public final class CrownLink extends BroadcastReceiver {
    private static final String ACTION = "dev.recmf.debug.CROWN";
    private static final String CLIENT = "dev.local.macros";
    private static final ExecutorService io = Executors.newSingleThreadExecutor();
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final UUID SERVICE = uuid(1), WRITE = uuid(2), NOTIFY = uuid(3);
    private static UUID uuid(int id) {
        return UUID.fromString("e49a300" + id + "-f69a-11e8-8eb2-f2801f1b9fd1");
    }
    private static volatile CrownLink current;
    private static volatile BluetoothGattCharacteristic disabling;
    private final Object connection;
    private final Context context;
    private final BluetoothGatt gatt;
    private volatile Session session;

    private CrownLink(Object c, Context app, BluetoothGatt g) {
        connection = c;
        context = app;
        gatt = g;
    }

    public static synchronized void ready(Object c, Context context, BluetoothGatt g) {
        if (Build.VERSION.SDK_INT < 34 || g == null) return;
        if (current != null) lost(current.connection);
        CrownLink link = new CrownLink(c, context.getApplicationContext(), g);
        try {
            link.context.registerReceiver(link, new IntentFilter(ACTION), Context.RECEIVER_EXPORTED);
            current = link;
            Log.i("WatchKeys", "Paired link ready");
        } catch (RuntimeException e) { Log.w("WatchKeys", "Receiver unavailable"); }
    }

    public static synchronized void lost(Object c) {
        CrownLink link = current;
        if (link == null || c != link.connection) return;
        current = null;
        link.context.unregisterReceiver(link);
        Session s = link.session;
        if (s != null) s.close("Watch disconnected");
    }

    public static boolean enable(BluetoothGattCharacteristic ch) {
        return ch != disabling;
    }
    public static byte[] cccd(BluetoothGattCharacteristic ch) {
        return enable(ch) ? BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                : BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE;
    }

    public static boolean receive(BluetoothGatt g, BluetoothGattCharacteristic ch, byte[] data) {
        if (!NOTIFY.equals(ch.getUuid())) return false;
        CrownLink link = current;
        if (link != null && link.gatt == g) {
            Session s = link.session;
            if (s != null) s.feed(data);
        }
        return true;
    }

    @Override public void onReceive(Context ctx, Intent intent) {
        if (this != current || !CLIENT.equals(getSentFromPackage()) || !ACTION.equals(intent.getAction())) return;
        Messenger peer = intent.getParcelableExtra("peer", Messenger.class);
        if (peer == null) return;
        Session s = session;
        if (!intent.getBooleanExtra("start", false)) {
            if (s != null && peer.equals(s.peer)) s.close("Stopped");
        } else if (s == null) {
            session = new Session(peer);
            io.execute(session::open);
        } else {
            send(peer, 0, 0, "Previous session closing. Try again shortly.");
        }
    }

    private static boolean send(Messenger peer, int type, int value, String text) {
        Message m = Message.obtain(null, type, value, 0);
        if (text != null) m.getData().putString("status", text);
        try { peer.send(m); return true; }
        catch (RemoteException e) { return false; }
    }

    // Run on our own worker so the BLE queue and its coroutine dispatcher can progress.
    private void enqueue(BluetoothGattCharacteristic ch, byte[] data) throws Exception {
        if (this != current) throw new IllegalStateException();
        Class<?> op = Class.forName("dev.recmf.ble.CmfConnection$GattOperation");
        Class<?> cont = Class.forName("kotlin.coroutines.Continuation");
        Object empty = Class.forName("kotlin.coroutines.EmptyCoroutineContext").getField("INSTANCE").get(null);
        CompletableFuture<Boolean> result = new CompletableFuture<>();
        Object k = Proxy.newProxyInstance(cont.getClassLoader(), new Class<?>[]{cont}, (p, m, a) -> {
            switch (m.getName()) {
                case "getContext": return empty;
                case "resumeWith": result.complete(Boolean.TRUE.equals(a[0])); break;
                case "hashCode": return System.identityHashCode(p);
                case "equals": return p == a[0];
                case "toString": return "WatchKeys";
            }
            return null;
        });
        Class<?> t = Class.forName(op.getName() + (data == null ? "$EnableNotifications" : "$Write"));
        Class<?> attr = BluetoothGattCharacteristic.class;
        Object task = data == null ? t.getConstructor(attr).newInstance(ch)
                : t.getConstructor(attr, byte[].class).newInstance(ch, data);
        Method method = connection.getClass().getDeclaredMethod("enqueue", op, cont);
        method.setAccessible(true);
        Object immediate = method.invoke(connection, task, k);
        if (immediate instanceof Boolean) result.complete((Boolean) immediate);
        if (!result.get(32, TimeUnit.SECONDS)) throw new IllegalStateException();
    }

    private final class Session implements IBinder.DeathRecipient {
        final Messenger peer;
        final Runnable timeout = () -> close("Session ended");
        final CountDownLatch end = new CountDownLatch(1);
        final Runnable noReply = () -> close("No response from watch");
        final CrownDecoder decoder = new CrownDecoder(this::key, this::ack, this::ended);
        BluetoothGattCharacteristic notify, write;
        boolean subscribed, requested, listening, closing;
        Session(Messenger peer) { this.peer = peer; }
        @Override public void binderDied() { close("App closed"); }

        void open() {
            try {
                peer.getBinder().linkToDeath(this, 0);
                main.postDelayed(timeout, 16 * 60_000L);
                BluetoothGattService service = gatt.getService(SERVICE);
                if (service == null || (notify = service.getCharacteristic(NOTIFY)) == null
                        || (write = service.getCharacteristic(WRITE)) == null) {
                    close("Key service unavailable on this watch");
                    return;
                }
                synchronized (this) { if (closing) return; }
                subscribed = true;
                enqueue(notify, null);
                synchronized (this) {
                    if (closing) return;
                    requested = true;
                    main.postDelayed(noReply, 10000);
                }
                command(0x20);
            } catch (Exception e) { close("Could not open watch keys"); }
        }

        void command(int code) throws Exception {
            enqueue(write, new byte[]{29, 16, -127, 5, 0, 0, 2, 0, (byte) code, 0});
        }
        synchronized void feed(byte[] data) {
            if (!requested) return;
            try { decoder.accept(data); }
            catch (IllegalArgumentException e) { close("Unsupported watch data"); }
        }
        void ack() {
            if (closing || listening) return;
            main.removeCallbacks(noReply);
            listening = true;
            if (!send(peer, 1, 0, "Listening")) close("App closed");
        }
        void key(int code) {
            if (listening && !closing && !send(peer, 2, code, null)) close("App closed");
        }
        void ended() {
            end.countDown();
            if (!closing) close("Watch ended stream");
        }
        synchronized void close(String reason) {
            if (closing) return;
            closing = true;
            send(peer, 0, 0, reason);
            io.execute(this::cleanup);
        }
        void cleanup() {
            main.removeCallbacks(noReply);
            main.removeCallbacks(timeout);
            if (requested && current == CrownLink.this && end.getCount() != 0) {
                try {
                    command(0x21);
                    if (!end.await(2, TimeUnit.SECONDS)) Log.w("WatchKeys", "Stop unconfirmed");
                } catch (Exception e) { Log.w("WatchKeys", "Stop failed"); }
            }
            if (subscribed && current == CrownLink.this) {
                disabling = notify;
                try { enqueue(notify, null); }
                catch (Exception e) { Log.w("WatchKeys", "Unsubscribe failed"); }
                finally { disabling = null; }
            }
            synchronized (this) { requested = false; decoder.reset(); }
            try { peer.getBinder().unlinkToDeath(this, 0); } catch (RuntimeException ignored) {}
            session = null;
        }
    }
}
