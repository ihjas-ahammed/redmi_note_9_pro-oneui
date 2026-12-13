package qr;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Quick replies for the CMF Watch Pro 2, hooked into reCMF.
 *
 * The watch keeps a list of canned replies (command 0x9073). When the user picks one for a message,
 * it sends 0xA06E with the notification's icon, timestamp, title and the chosen text. We find the
 * matching notification on the phone and fire its reply action, then tell the watch (0x906E).
 *
 * Everything touching reCMF classes goes through reflection so this compiles on its own.
 */
public final class QR {
    private static final String TAG = "QuickReply";
    private static final int CMD_LIST_SET = 0x9073;
    private static final int CMD_RESULT = 0x906E;
    private static final int CMD_WATCH_REPLY = 0xA06E;

    private static volatile Object conn;          // dev.recmf.ble.CmfConnection
    private static volatile Object sentFor;       // connection the list was last sent on
    private static volatile long sentMtime;
    private static volatile long firstSeen;
    private static volatile NotificationListenerService relay;
    private static volatile boolean poller;

    private QR() {}

    // ---- hooks called from patched reCMF code ----

    /** CmfConnection.send entry. */
    public static void conn(Object connection, Object command) {
        if (connection != conn) { conn = connection; firstSeen = System.currentTimeMillis(); }
        startPoller();
    }

    /** CmfCodec.decode entry: log the header of every incoming frame (diagnostics, header only). */
    public static void raw(byte[] f) {
        try {
            if (f == null || f.length < 11) return;
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 11; i++) b.append(String.format("%02x", f[i]));
            Log.w(TAG, "rx " + b + " len=" + f.length);
        } catch (Throwable t) { }
    }

    /** NotificationRelay.onCreate. */
    public static void relay(NotificationListenerService svc) {
        relay = svc;
        startPoller();
    }

    /** CmfCodec.decode: a frame with an unknown command id. */
    public static void unknown(Integer cmd1, Integer cmd2, byte[] body) {
        try {
            if (cmd2 != null && cmd2 == CMD_WATCH_REPLY && body != null) handleReply(body);
        } catch (Throwable t) {
            Log.w(TAG, "unknown: " + t);
        }
    }

    /** WatchNotification.toPayload: payload[1] bit 1 appears to tell the watch the message can be replied to. */
    public static byte[] fix(byte[] payload) {
        try {
            if (payload != null && payload.length > 2) {
                int icon = payload[0] & 0xff;
                // messaging apps: WhatsApp(8), Snapchat(9), WhatsApp Business(10), Truecaller(11), Telegram(12), Messenger(13), IMO(14)
                if (icon >= 8 && icon <= 14) payload[1] |= 2;
            }
        } catch (Throwable t) {
            Log.w(TAG, "fix: " + t);
        }
        return payload;
    }

    /** CmfCodec.decode: a frame reCMF treats as the acknowledgement of a known command (0xA06E acks 0x906E). */
    public static void ack(int cmd1, int cmd2, byte[] body) {
        unknown(cmd1, cmd2, body);
    }

    /**
     * NotificationRelay only forwards a notification key once, and WhatsApp reuses one key per chat, so
     * every later message in a chat was dropped until the notification was dismissed. Make the
     * duplicate check content-aware: key + message time + text.
     */
    public static String dedupeKey(StatusBarNotification sbn, String key) {
        try {
            Notification n = sbn.getNotification();
            CharSequence text = n.extras.getCharSequence(Notification.EXTRA_TEXT);
            return key + "#" + n.when + "#" + (text == null ? 0 : text.toString().hashCode());
        } catch (Throwable t) {
            return key;
        }
    }

    // ---- list sync ----

    private static File dir() {
        NotificationListenerService r = relay;
        return r == null ? null : r.getFilesDir();
    }

    private static List<String> readReplies() {
        List<String> out = new ArrayList<>();
        File d = dir();
        if (d == null) return out;
        File f = new File(d, "quick_replies.txt");
        try {
            if (!f.exists()) {
                try (FileOutputStream o = new FileOutputStream(f)) {
                    o.write("Ok\nYes\nNo\nOn my way\nCall you later\n".getBytes(StandardCharsets.UTF_8));
                }
            }
            byte[] b = new byte[(int) f.length()];
            try (java.io.FileInputStream in = new java.io.FileInputStream(f)) {
                int n = 0;
                while (n < b.length) { int r = in.read(b, n, b.length - n); if (r < 0) break; n += r; }
            }
            for (String line : new String(b, StandardCharsets.UTF_8).split("\n")) {
                line = line.trim();
                if (!line.isEmpty() && out.size() < MAX_TOTAL) out.add(line);
            }
        } catch (Exception e) {
            Log.w(TAG, "read replies: " + e);
        }
        return out;
    }

    static final int MAX_REPLIES = 10;      // the watch clamps the count to 10 (one set)
    static final int MAX_TOTAL = 100;       // 10 sets of 10; dial 00 to move to the next set
    static final int MAX_BYTES = 100;       // per reply; the watch stores up to 420

    private static int setIndex(int total) {
        File d = dir();
        int sets = Math.max(1, (total + MAX_REPLIES - 1) / MAX_REPLIES);
        int cur = 0;
        try {
            File f = new File(d, "qr_set");
            if (!f.exists()) { try (FileOutputStream o = new FileOutputStream(f)) { o.write("0\n".getBytes()); } }
            byte[] b = new byte[16];
            try (java.io.FileInputStream in = new java.io.FileInputStream(f)) { int n = in.read(b); cur = Integer.parseInt(new String(b, 0, Math.max(n, 0)).trim()); }
        } catch (Exception e) { cur = 0; }
        return ((cur % sets) + sets) % sets;
    }

    /** The ten replies of the active set. */
    static List<String> activeSet(List<String> all) {
        int s = setIndex(all.size());
        int from = s * MAX_REPLIES;
        Log.w(TAG, "set " + (s + 1) + " of " + Math.max(1, (all.size() + MAX_REPLIES - 1) / MAX_REPLIES));
        List<String> set = new ArrayList<>(all.subList(Math.min(from, all.size()), Math.min(from + MAX_REPLIES, all.size())));
        String first = readFirst();
        if (!first.isEmpty()) {            // typed from the watch (00 + keypad digits): goes first, pushes the rest down
            set.remove(first);
            set.add(0, first);
            while (set.size() > MAX_REPLIES) set.remove(set.size() - 1);
        }
        return set;
    }

    private static String readFirst() {
        try {
            File f = new File(dir(), "qr_first");
            if (!f.exists()) { new FileOutputStream(f).close(); return ""; }
            byte[] b = new byte[(int) Math.min(f.length(), 200)];
            try (java.io.FileInputStream in = new java.io.FileInputStream(f)) { int n = in.read(b); return new String(b, 0, Math.max(n, 0), StandardCharsets.UTF_8).trim(); }
        } catch (Exception e) { return ""; }
    }

    /** Logical list data: [count][ (id)(len u16 LE)(text) ]* */
    static byte[] listData(List<String> replies) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        int n = Math.min(replies.size(), MAX_REPLIES);
        o.write(n);
        int id = 1;
        for (int i = 0; i < n; i++) {
            byte[] t = replies.get(i).getBytes(StandardCharsets.UTF_8);
            if (t.length > MAX_BYTES) t = java.util.Arrays.copyOf(t, MAX_BYTES);
            o.write(id++);
            o.write(t.length & 0xff);
            o.write((t.length >> 8) & 0xff);
            o.write(t, 0, t.length);
        }
        return o.toByteArray();
    }

    /**
     * The watch wants every chunk's plaintext to start with the mode byte 1 and reassembles the rest.
     * reCMF's codec cuts the payload into chunks of `chunk` bytes, so put a 1 at the start of each.
     */
    static byte[] listPayload(List<String> replies, int chunk) {
        byte[] d = listData(replies);
        if (chunk <= 1) {            // codec will not split: one frame
            byte[] one = new byte[d.length + 1];
            one[0] = 1;
            System.arraycopy(d, 0, one, 1, d.length);
            return one;
        }
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (int i = 0; i < d.length; i += chunk - 1) {
            o.write(1);
            o.write(d, i, Math.min(chunk - 1, d.length - i));
        }
        return o.toByteArray();
    }

    /** Payload bytes the codec puts in one chunk: (mtu-11)/16*16 - 5, or 0 when it will not split. */
    private static int chunkSize(Object connection) {
        try {
            for (java.lang.reflect.Field f : connection.getClass().getDeclaredFields()) {
                if (f.getType().getName().equals("dev.recmf.protocol.CmfCodec")) {
                    f.setAccessible(true);
                    Object codec = f.get(connection);
                    int mtu = (Integer) codec.getClass().getMethod("getMtu").invoke(codec);
                    int c = (mtu - 11) / 16 * 16 - 5;
                    Log.w(TAG, "mtu " + mtu + " chunk " + c);
                    return c;
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "chunkSize: " + t);
        }
        return 0;
    }

    private static void startPoller() {
        if (poller) return;
        poller = true;
        Thread t = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(3000);
                    maybeSendList();
                } catch (Throwable e) {
                    Log.w(TAG, "poll: " + e);
                }
            }
        }, "qr-poll");
        t.setDaemon(true);
        t.start();
    }

    /** Changes whenever the reply list or the active set changes. */
    private static long stamp(File d) {
        File a = new File(d, "quick_replies.txt"), b = new File(d, "qr_set"), c = new File(d, "qr_first");
        return ((a.exists() ? a.lastModified() : 0) * 31 + (b.exists() ? b.lastModified() : 0)) * 31 + (c.exists() ? c.lastModified() : 0);
    }

    private static void maybeSendList() throws Exception {
        Object c = conn;
        File d = dir();
        if (c == null || d == null) return;
        File f = new File(d, "quick_replies.txt");
        File trig = new File(d, "qr_send");
        long mt = stamp(d);
        boolean force = trig.exists();
        boolean fresh = c != sentFor && System.currentTimeMillis() - firstSeen > 8000;
        if (!(force || fresh || (sentFor == c && mt != sentMtime))) return;
        if (force) trig.delete();
        List<String> r = activeSet(readReplies());
        sentFor = c;
        sentMtime = stamp(d);
        Log.w(TAG, "sending " + r.size() + " quick replies");
        send(c, CMD_LIST_SET, listPayload(r, chunkSize(c)));
    }

    // ---- sending through reCMF's own codec ----

    private static Object command(int cmd2) throws Exception {
        Class<?> k = Class.forName("dev.recmf.protocol.CmfCommand");
        String name = cmd2 == CMD_LIST_SET ? "QUICK_REPLY_LIST_SET" : "QUICK_REPLY_RESULT";
        return k.getField(name).get(null);
    }

    private static void send(Object connection, int cmd2, byte[] payload) throws Exception {
        Object cmd = command(cmd2);
        Class<?> cont = Class.forName("kotlin.coroutines.Continuation");
        Class<?> ectx = Class.forName("kotlin.coroutines.EmptyCoroutineContext");
        final Object ctx = ectx.getField("INSTANCE").get(null);
        Object k = Proxy.newProxyInstance(cont.getClassLoader(), new Class<?>[]{cont}, new InvocationHandler() {
            @Override public Object invoke(Object p, Method m, Object[] a) {
                if (m.getName().equals("getContext")) return ctx;
                return null;
            }
        });
        Method send = null;
        for (Method m : connection.getClass().getMethods()) {
            if (m.getName().equals("send") && m.getParameterTypes().length == 3) { send = m; break; }
        }
        if (send == null) throw new IllegalStateException("no send()");
        send.invoke(connection, cmd, payload, k);
    }

    // ---- watch reply ----

    private static void handleReply(byte[] p) throws Exception {
        // [1][icon][0][time u32 BE][nameLen][name][text]
        if (p.length < 9) return;
        int icon = p[1] & 0xff;
        long time = ((p[3] & 0xffL) << 24) | ((p[4] & 0xffL) << 16) | ((p[5] & 0xffL) << 8) | (p[6] & 0xffL);
        int nl = p[7] & 0xff;
        if (8 + nl > p.length) return;
        String name = new String(p, 8, nl, StandardCharsets.UTF_8);
        String text = new String(p, 8 + nl, p.length - 8 - nl, StandardCharsets.UTF_8);
        int z = text.indexOf('\0');
        if (z >= 0) text = text.substring(0, z);
        Log.w(TAG, "watch reply icon=" + icon + " time=" + time + " name=" + name.length() + "ch text=" + text.length() + "ch");
        boolean ok = reply(name, time, text);
        Object c = conn;
        if (c != null) send(c, CMD_RESULT, new byte[]{(byte) (ok ? 0 : 1), 0});
    }

    private static boolean reply(String name, long time, String text) {
        NotificationListenerService r = relay;
        if (r == null) return false;
        StatusBarNotification best = null;
        long bestScore = Long.MIN_VALUE;
        try {
            for (StatusBarNotification s : r.getActiveNotifications()) {
                Notification.Action act = replyAction(s.getNotification());
                if (act == null) continue;
                CharSequence title = s.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE);
                String t = title == null ? "" : title.toString();
                boolean titleOk = !name.isEmpty() && (t.equals(name) || t.startsWith(name) || name.startsWith(t) && !t.isEmpty());
                long diff = Math.abs(s.getPostTime() / 1000 - time);
                long score = (titleOk ? 1_000_000_000L : 0) - Math.min(diff, 500_000_000L)
                        + (s.getPackageName().startsWith("com.whatsapp") ? 1000 : 0);
                if (score > bestScore) { bestScore = score; best = s; }
            }
        } catch (Throwable e) {
            Log.w(TAG, "scan: " + e);
        }
        if (best == null) { Log.w(TAG, "no notification with a reply action"); return false; }
        try {
            Notification.Action a = replyAction(best.getNotification());
            RemoteInput[] ri = a.getRemoteInputs();
            Intent i = new Intent();
            Bundle b = new Bundle();
            for (RemoteInput in : ri) b.putCharSequence(in.getResultKey(), text);
            RemoteInput.addResultsToIntent(ri, i, b);
            a.actionIntent.send(r, 0, i);
            Log.w(TAG, "replied via " + best.getPackageName());
            return true;
        } catch (Throwable e) {
            Log.w(TAG, "reply failed: " + e);
            return false;
        }
    }

    private static Notification.Action replyAction(Notification n) {
        if (n == null || n.actions == null) return null;
        Notification.Action fallback = null;
        for (Notification.Action a : n.actions) {
            RemoteInput[] ri = a.getRemoteInputs();
            if (ri == null || ri.length == 0 || a.actionIntent == null) continue;
            if (a.getSemanticAction() == Notification.Action.SEMANTIC_ACTION_REPLY) return a;
            if (fallback == null) fallback = a;
        }
        return fallback;
    }
}
