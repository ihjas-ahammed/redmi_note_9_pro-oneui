package ai.meta.miles.api;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ProviderInfo;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.ParcelFileDescriptor;
import android.os.RemoteException;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Client of the Miles API. Copy this one file into an app; it needs nothing but
 * the Android SDK (no Gradle, no AndroidX, no AIDL, Java 7 or newer).
 *
 * <p>AndroidManifest.xml, next to {@code <application>}:
 *
 * <pre>{@code <queries><package android:name="ai.meta.miles"/></queries>}</pre>
 *
 * <p>Use: {@link #connect} once, then {@link #run} (background thread) or {@link #runAsync}.
 */
public final class MilesApi {
    /** See everything in Miles. */
    public static final String READ = "read";
    /** Change Miles data. */
    public static final String WRITE = "write";
    /** Phones, PCs, files, code sessions and the raw database. */
    public static final String CONTROL = "control";

    public static final String PACKAGE = "ai.meta.miles";
    private static final String AUTHORITY = "ai.meta.miles.api";
    private static final Uri ROOT = Uri.parse("content://" + AUTHORITY);

    private MilesApi() {}

    /** Whether a Miles with this API is installed. */
    public static boolean isAvailable(Context context) {
        ProviderInfo p = context.getPackageManager().resolveContentProvider(AUTHORITY, 0);
        return p != null && PACKAGE.equals(p.packageName);
    }

    /** What the user has allowed this app: READ, WRITE, CONTROL. Empty: call {@link #connect}. */
    public static Set<String> access(Context context) throws MilesException {
        String[] a = call(context, "status", null).getStringArray("access");
        return new HashSet<String>(Arrays.asList(a == null ? new String[0] : a));
    }

    /** Whether someone is signed in to Miles. Without that every command with data fails. */
    public static boolean isSignedIn(Context context) throws MilesException {
        return call(context, "status", null).getBoolean("signedIn");
    }

    /**
     * Asks the user for access, on a page of Miles. The answer comes to {@code
     * Activity.onActivityResult}: RESULT_OK when something was allowed. The user can allow less than
     * was asked, so check {@link #access} afterwards.
     */
    public static void connect(Activity activity, int requestCode, String... access) {
        activity.startActivityForResult(connectIntent(access), requestCode);
    }

    /** The same for an ActivityResultLauncher. It must be started for a result. */
    public static Intent connectIntent(String... access) {
        return new Intent("ai.meta.miles.api.CONNECT").setPackage(PACKAGE).putExtra("access", access);
    }

    /** Gives the access back. */
    public static void disconnect(Context context) throws MilesException {
        call(context, "disconnect", null);
    }

    /**
     * Runs a command and waits for it, for example {@code run(context, "health", "water", "+1")}. Each
     * argument is one string; there is no quoting. Not on the main thread: a call takes from under a
     * second to some seconds.
     */
    public static Result run(Context context, String... args) throws MilesException {
        return new Request(args).run(context);
    }

    /** Runs a command in the background. The callback comes on the main thread. */
    public static void runAsync(Context context, Callback callback, String... args) {
        new Request(args).runAsync(context, callback);
    }

    /** Calls {@code changed} on the main thread whenever the running task of Miles changes. */
    public static ContentObserver watchTimer(Context context, final Runnable changed) {
        ContentObserver observer =
                new ContentObserver(new Handler(Looper.getMainLooper())) {
                    @Override
                    public void onChange(boolean self) {
                        changed.run();
                    }
                };
        context.getContentResolver()
                .registerContentObserver(Uri.withAppendedPath(ROOT, "timer"), false, observer);
        return observer; // End it with getContentResolver().unregisterContentObserver(observer).
    }

    /**
     * A command for the watch, straight to it: {@code watch(context, "face_show", null, "id", "3")}.
     * The commands are in the guide under "Watch". {@code file} is the face for face_add and face_put,
     * else null. Not on the main thread. Since API 2 (Miles build 2127010104).
     */
    public static JSONObject watch(Context context, String op, File file, String... namesAndValues)
            throws MilesException {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            throw new IllegalStateException("MilesApi.watch on the main thread");
        }
        Bundle args = new Bundle();
        for (int i = 0; i + 1 < namesAndValues.length; i += 2) {
            args.putString(namesAndValues[i], namesAndValues[i + 1]);
        }
        Bundle all = new Bundle();
        all.putString("op", op);
        all.putBundle("args", args);
        ParcelFileDescriptor fd = null;
        try {
            if (file != null) {
                fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
                all.putParcelable("file", fd);
            }
            Bundle b = call(context, "watch", all);
            String error = b.getString("error");
            if (error != null) throw new MilesException(error, null);
            return new JSONObject(b.getString("json", "{}"));
        } catch (IOException e) {
            throw new MilesException("the file could not be read: " + e.getMessage(), e);
        } catch (JSONException e) {
            throw new MilesException("Miles gave no JSON", e);
        } finally {
            if (fd != null) {
                try {
                    fd.close();
                } catch (IOException ignored) {
                    // Nothing is left to do with it.
                }
            }
        }
    }

    /** Calls {@code changed} on the main thread whenever the state of the watch changes. Since API 2. */
    public static ContentObserver watchWatch(Context context, final Runnable changed) {
        ContentObserver observer =
                new ContentObserver(new Handler(Looper.getMainLooper())) {
                    @Override
                    public void onChange(boolean self) {
                        changed.run();
                    }
                };
        context.getContentResolver()
                .registerContentObserver(Uri.withAppendedPath(ROOT, "watch"), false, observer);
        return observer; // End it with getContentResolver().unregisterContentObserver(observer).
    }

    /**
     * The keys and the crown of the watch, until {@link WatchSession#close}, at most 16 minutes. One
     * app at a time. Not on the main thread. Since API 2.
     */
    public static WatchSession watchKeys(Context context, WatchListener listener) throws MilesException {
        return new WatchSession(context, "keys", listener);
    }

    /**
     * Moves a face that draws the weather: change a copy of {@link WatchSession#base} and give it to
     * {@link WatchSession#show}, as often as you like; what the watch has no time for is skipped.
     * Closing brings the real weather back. Not on the main thread. Since API 2.
     */
    public static WatchSession watchDial(Context context, WatchListener listener) throws MilesException {
        return new WatchSession(context, "dial", listener);
    }

    /** All calls come on the main thread. */
    public interface WatchListener {
        void onStarted();

        /** Only for {@link #watchKeys}. */
        void onKey(int code);

        /** It is over, also when nobody closed it: {@code why} says what happened. */
        void onEnded(String why);
    }

    /** An open line to the watch. Miles ends it when this app dies or the watch disconnects. */
    public static final class WatchSession {
        /** For the dial: the 199 bytes of the weather as the watch has it now. Else null. */
        public final byte[] base;

        private final Messenger miles;

        WatchSession(Context context, String kind, final WatchListener listener) throws MilesException {
            Messenger mine =
                    new Messenger(
                            new Handler(Looper.getMainLooper()) {
                                private boolean over;

                                @Override
                                public void handleMessage(Message m) {
                                    if (over) return;
                                    if (m.what == 1) listener.onStarted();
                                    if (m.what == 2) listener.onKey(m.arg1);
                                    if (m.what == 0) {
                                        over = true;
                                        listener.onEnded(m.getData().getString("text", ""));
                                    }
                                }
                            });
            Bundle b = new Bundle();
            b.putString("kind", kind);
            b.putBinder("client", mine.getBinder());
            b = call(context, "watch_session", b);
            String error = b.getString("error");
            if (error != null) throw new MilesException(error, null);
            miles = new Messenger(b.getBinder("session"));
            base = b.getByteArray("base");
        }

        /** The next picture for the dial, 199 bytes. Any thread. */
        public void show(byte[] weather) {
            Bundle b = new Bundle();
            b.putByteArray("data", weather);
            send(1, b);
        }

        public void close() {
            send(2, null);
        }

        private void send(int what, Bundle data) {
            Message m = Message.obtain(null, what);
            if (data != null) m.setData(data);
            try {
                miles.send(m);
            } catch (RemoteException ignored) {
                // Miles is gone, and the session with it.
            }
        }
    }

    public interface Callback {
        /** {@code error} is null when Miles answered; the command itself may still have failed. */
        void onResult(Result result, MilesException error);
    }

    /** Miles is not there, or did not take the call. */
    public static final class MilesException extends Exception {
        MilesException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /** One command with everything that can go with it. */
    public static final class Request {
        private final Bundle extras = new Bundle();
        private final Map<String, File> files = new LinkedHashMap<String, File>();

        public Request(String... args) {
            extras.putStringArray("args", args);
        }

        /** Text for an argument "-". */
        public Request stdin(String text) {
            extras.putString("stdin", text);
            return this;
        }

        /** Gives the command a file, to be named in an argument: {@code "@note.txt"}, {@code "photo.jpg"}. */
        public Request file(String name, File file) {
            files.put(name, file);
            return this;
        }

        /** Text for people in {@link Result#out} instead of JSON. */
        public Request asText() {
            extras.putBoolean("json", false);
            return this;
        }

        /** Default 60 seconds, at most 15 minutes. */
        public Request timeout(long milliseconds) {
            extras.putLong("timeoutMs", milliseconds);
            return this;
        }

        public Result run(Context context) throws MilesException {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                throw new IllegalStateException("MilesApi.run on the main thread; use runAsync");
            }
            List<ParcelFileDescriptor> open = new ArrayList<ParcelFileDescriptor>();
            try {
                Bundle given = new Bundle();
                for (Map.Entry<String, File> e : files.entrySet()) {
                    ParcelFileDescriptor fd =
                            ParcelFileDescriptor.open(e.getValue(), ParcelFileDescriptor.MODE_READ_ONLY);
                    open.add(fd);
                    given.putParcelable(e.getKey(), fd);
                }
                Bundle all = new Bundle(extras);
                all.putBundle("files", given);
                return new Result(call(context, "run", all));
            } catch (IOException e) {
                throw new MilesException("a file could not be read: " + e.getMessage(), e);
            } finally {
                for (ParcelFileDescriptor fd : open) {
                    try {
                        fd.close();
                    } catch (IOException ignored) {
                        // Nothing is left to do with it.
                    }
                }
            }
        }

        public void runAsync(Context context, final Callback callback) {
            final Context app = context.getApplicationContext();
            new Thread("miles-api") {
                @Override
                public void run() {
                    Result r = null;
                    MilesException e = null;
                    try {
                        r = Request.this.run(app);
                    } catch (MilesException x) {
                        e = x;
                    }
                    final Result result = r;
                    final MilesException error = e;
                    new Handler(Looper.getMainLooper())
                            .post(
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            callback.onResult(result, error);
                                        }
                                    });
                }
            }.start();
        }
    }

    /** The answer to one command. */
    public static final class Result {
        /** 0 done, 1 failed, 2 not understood (nothing was done). */
        public final int code;
        /** The whole answer: JSON, or text after {@link Request#asText}. */
        public final String out;
        /** With {@link Request#asText}: why it failed. */
        public final String err;

        private final Bundle files;

        Result(Bundle b) throws IOException {
            code = b.getInt("code", 1);
            err = b.getString("err", "");
            ParcelFileDescriptor large = b.getParcelable("outFile");
            if (large == null) {
                out = b.getString("out", "");
            } else {
                ByteArrayOutputStream text = new ByteArrayOutputStream();
                copy(large, text);
                out = text.toString("UTF-8");
            }
            Bundle f = b.getBundle("files");
            files = f == null ? new Bundle() : f;
        }

        public boolean ok() {
            return code == 0;
        }

        /** The JSON answer: ok, data, error, candidates, changes, undo, messages. */
        public JSONObject json() throws JSONException {
            return new JSONObject(out);
        }

        /** "data" as an object; empty when the command gives none. */
        public JSONObject object() throws JSONException {
            JSONObject o = json().optJSONObject("data");
            return o == null ? new JSONObject() : o;
        }

        /** "data" as a list; empty when the command gives none. */
        public JSONArray array() throws JSONException {
            JSONArray a = json().optJSONArray("data");
            return a == null ? new JSONArray() : a;
        }

        /** Why the command failed, or null. */
        public String error() {
            if (ok()) return null;
            try {
                return json().optString("error", err);
            } catch (JSONException e) {
                return err.length() > 0 ? err : out;
            }
        }

        /** Names of the files that the command made, such as a screenshot. */
        public Set<String> fileNames() {
            return files.keySet();
        }

        /** Saves a file that the command made. Works once for each file. */
        public void save(String name, File to) throws IOException {
            ParcelFileDescriptor fd = files.getParcelable(name);
            if (fd == null) throw new IOException("no file " + name);
            OutputStream out = new FileOutputStream(to);
            try {
                copy(fd, out);
            } finally {
                out.close();
            }
        }
    }

    private static void copy(ParcelFileDescriptor from, OutputStream to) throws IOException {
        InputStream in = new ParcelFileDescriptor.AutoCloseInputStream(from);
        try {
            byte[] part = new byte[16384];
            for (int n = in.read(part); n >= 0; n = in.read(part)) to.write(part, 0, n);
        } finally {
            in.close();
        }
    }

    private static Bundle call(Context context, String method, Bundle extras) throws MilesException {
        if (!isAvailable(context)) {
            throw new MilesException("Miles is not installed, is too old, or <queries> is missing", null);
        }
        Bundle b;
        try {
            b = context.getContentResolver().call(ROOT, method, null, extras);
        } catch (RuntimeException e) {
            throw new MilesException("Miles did not take the call: " + e.getMessage(), e);
        }
        if (b == null) throw new MilesException("Miles did not answer", null);
        b.setClassLoader(MilesApi.class.getClassLoader());
        return b;
    }
}
