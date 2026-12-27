package dev.local.macros;

import android.app.BroadcastOptions;
import android.content.*;
import android.os.*;
import android.util.Log;

/** Our end of WatchLink: finds it in reCMF, loading it there first if needed. Main thread only. */
final class LinkClient {
    interface Listener { void ready(); void failed(String why); void text(String s); }

    private static final String RECMF = "dev.recmf.debug";
    private final Context c;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper(), this::receive);
    private final Messenger here = new Messenger(main);
    private final Runnable ask = this::ask;
    private Messenger there;
    private int tries;
    private boolean closed;

    LinkClient(Context c, Listener listener) { this.c = c; this.listener = listener; ask(); }

    private void ask() {
        if (closed || there != null) return;
        if (tries == 1) new Thread(() -> { // nobody answered: not loaded since reCMF started
            try {
                // Android cuts the path at the first "=", and app folders have those in their names, so load a copy.
                String so = "/data/data/" + RECMF + "/code_cache/watchlink.so";
                Log.w("WatchLink", "loading: " + AdbShell.run("rm -f " + so + "; cp '" + c.getApplicationInfo().nativeLibraryDir
                        + "/libwatchlink.so' " + so + " && chmod 755 " + so + " && am attach-agent " + RECMF + " '" + so + "=" + c.getPackageCodePath() + "' 2>&1"));
            } catch (Exception e) { Log.w("WatchLink", e); }
        }).start();
        if (++tries > 14) { listener.failed("reCMF does not answer"); return; }
        c.sendBroadcast(new Intent(WatchLink.ACTION).setPackage(RECMF).putExtra("peer", here), null,
                BroadcastOptions.makeBasic().setShareIdentityEnabled(true).toBundle());
        main.postDelayed(ask, 400);
    }

    private boolean receive(Message m) {
        if (closed) return true;
        if (m.what == WatchLink.READY && there == null) {
            there = m.replyTo;
            main.removeCallbacks(ask);
            listener.ready();
        } else if (m.what == WatchLink.TEXT) listener.text(m.getData().getString("text", ""));
        return true;
    }

    void send(int what, int value, int second, String text) {
        if (there == null) return;
        Message m = Message.obtain(null, what, value, second);
        if (text != null) m.getData().putString("text", text);
        m.replyTo = here;
        try { there.send(m); }
        catch (RemoteException e) { // reCMF restarted: load it again
            there = null;
            tries = 0;
            ask();
        }
    }

    void send(int what) { send(what, 0, 0, null); }

    /** Without having turned anything. */
    void leave() { closed = true; main.removeCallbacksAndMessages(null); }

    void close() {
        send(WatchLink.STOP);
        closed = true;
        main.removeCallbacksAndMessages(null);
    }
}
