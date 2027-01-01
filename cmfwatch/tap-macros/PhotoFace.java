package dev.local.macros;

import ai.meta.miles.api.MilesApi;
import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.util.Log;
import java.io.File;
import java.nio.file.Files;

/**
 * Dial 77 or 771: the newest picture in the gallery as watchface, 772 the one before it, up to 779. One more digit (2, 4, 5,
 * 6, 8) shows a part of it larger, by its place on the dial pad: 7715 the middle of the newest, 7722 the top of the second.
 * 770 takes it off the watch. All use one place on the watch, found by the id of the face put there last.
 */
public final class PhotoFace extends Service {
    static final int CLEAR = -1;
    private static final int NONE = -2;
    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean busy;
    private int want = NONE;    // asked for while busy: only the latest counts
    private int wantCut;
    private String picture;     // which one and which part
    private boolean clearing;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("photo", MODE_PRIVATE); }

    @Override public IBinder onBind(Intent i) { return null; }
    @Override public int onStartCommand(Intent i, int flags, int id) {
        startForeground(51, note("Watch photo", "Working").setOngoing(true).build());
        want = i == null ? NONE : i.getIntExtra("n", 0);
        wantCut = i == null ? 0 : i.getIntExtra("cut", 0);
        if (!busy) next();
        return START_NOT_STICKY;
    }
    private Notification.Builder note(String title, String text) {
        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("watch_keys", "Watch keys", NotificationManager.IMPORTANCE_LOW));
        return new Notification.Builder(this, "watch_keys").setSmallIcon(android.R.drawable.ic_menu_gallery).setContentTitle(title).setContentText(text);
    }
    /** Not ongoing, so the watch shows it too. */
    private void tell(String title, String text) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.cancel(52);
        nm.notify(52, note(title, text).setTimeoutAfter(15000).build());
    }

    private void next() {
        if (want == NONE) { stopSelf(); return; }
        int n = want, cut = wantCut;
        want = NONE;
        clearing = n == CLEAR;
        busy = true;
        new Thread(() -> {
            try {
                File f = new File(getFilesDir(), "photo.bin");
                boolean same = false;
                if (!clearing) {
                    long found = find(n);
                    picture = found + "/" + cut;
                    same = picture.equals(prefs(this).getString("shown", ""));
                    if (!same) {
                        long began = SystemClock.elapsedRealtime();
                        byte[] face = PhotoBin.build(load(found, cut), "Photo");
                        Files.write(f.toPath(), face);
                        Log.w("PhotoFace", "face of " + face.length + " bytes in " + (SystemClock.elapsedRealtime() - began) + " ms");
                    }
                }
                int id = prefs(this).getInt("id", 0), now = 0;
                if (clearing) MilesApi.watch(this, "face_remove", null, "id", "" + id);
                else {
                    if (!same) main.post(() -> tell("Photo is on its way", "It appears by itself in a few seconds"));
                    now = MilesApi.watch(this, "face_put", f, "id", "" + id, "unchanged", "" + same).getInt("id");
                }
                String done = "ok " + now;
                main.post(() -> finish(done));
            } catch (Exception e) { Log.w("PhotoFace", e); main.post(() -> finish("failed: " + (e instanceof SecurityException ? "Allow photos for Tap Macros" : e.getMessage()))); }
        }, "photo").start();
    }

    private long find(int n) {
        Bundle q = new Bundle();
        // Written out: QUERY_ARG_SORT_DIRECTION only turns the last of several columns around, which gave the oldest picture.
        q.putString(android.content.ContentResolver.QUERY_ARG_SQL_SORT_ORDER, MediaStore.Images.Media.DATE_ADDED + " DESC, " + MediaStore.Images.Media._ID + " DESC");
        q.putInt(android.content.ContentResolver.QUERY_ARG_LIMIT, n + 1);
        try (Cursor c = getContentResolver().query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, new String[]{MediaStore.Images.Media._ID}, q, null)) {
            if (c == null || !c.moveToPosition(n)) throw new IllegalStateException("No such picture");
            return c.getLong(0);
        }
    }

    /** The middle square, turned the right way up, or a square half as wide at a place of the dial pad (1 to 9). */
    private Bitmap load(long id, int cut) throws Exception {
        Uri uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id);
        Bitmap b = ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(), uri), (d, info, s) -> {
            int w = info.getSize().getWidth(), h = info.getSize().getHeight(), side = PhotoBin.SIDE;
            double k = Math.max((double) side / w, (double) side / h) * (cut == 0 ? 1 : 2);
            int tw = Math.max(side, (int) Math.round(w * k)), th = Math.max(side, (int) Math.round(h * k));
            d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            d.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB));
            d.setTargetSize(tw, th);
            int place = cut == 0 ? 4 : cut - 1, x = (tw - side) * (place % 3) / 2, y = (th - side) * (place / 3) / 2;
            d.setCrop(new Rect(x, y, x + side, y + side));
        });
        Bitmap solid = Bitmap.createBitmap(PhotoBin.SIDE, PhotoBin.SIDE, Bitmap.Config.ARGB_8888); // black where it is transparent
        Canvas c = new Canvas(solid);
        c.drawColor(Color.BLACK);
        c.drawBitmap(b, 0, 0, null);
        return solid;
    }

    private void finish(String s) {
        Log.w("PhotoFace", s);
        if (s.startsWith("ok ")) prefs(this).edit().putInt("id", Integer.parseInt(s.substring(3))).putString("shown", clearing ? "" : picture).commit();
        else {
            prefs(this).edit().putString("shown", "").commit();
            tell(clearing ? "Photo not removed" : "Photo not sent", s.replaceFirst("^failed: ", ""));
        }
        busy = false;
        next();
    }
}
