package dev.local.macros;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

/** Serves Miles voice clips (files/miles/<token>.ogg|m4a) read-only to apps we grant. Not exported. */
public final class AudioShare extends ContentProvider {
    static final String AUTHORITY = "dev.local.macros.audio";
    static final String NAME = "[A-Za-z0-9-]+\\.(ogg|m4a)";

    static File dir(Context c) { return new File(c.getFilesDir(), "miles"); }
    static Uri uri(File f) { return Uri.parse("content://" + AUTHORITY + "/" + f.getName()); }
    static String mime(String name) { return name.endsWith(".ogg") ? "audio/ogg" : "audio/mp4"; }

    private File file(Uri uri) throws FileNotFoundException {
        String name = uri.getLastPathSegment();
        if (name == null || !name.matches(NAME) || uri.getPathSegments().size() != 1) throw new FileNotFoundException();
        File f = new File(dir(getContext()), name);
        if (!f.isFile()) throw new FileNotFoundException();
        return f;
    }

    @Override public boolean onCreate() { return true; }
    @Override public String getType(Uri uri) { return mime(String.valueOf(uri.getLastPathSegment())); }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) throw new FileNotFoundException("Read only");
        return ParcelFileDescriptor.open(file(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Cursor query(Uri uri, String[] projection, String sel, String[] args, String order) {
        File f;
        try { f = file(uri); } catch (FileNotFoundException e) { return null; }
        String[] cols = projection != null ? projection : new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor c = new MatrixCursor(cols, 1);
        Object[] row = new Object[cols.length];
        for (int i = 0; i < cols.length; i++) {
            if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) row[i] = (f.getName().startsWith("voice-") ? "Voice message." : "Voice to Miles.") + (f.getName().endsWith(".ogg") ? "ogg" : "m4a");
            else if (OpenableColumns.SIZE.equals(cols[i])) row[i] = f.length();
        }
        c.addRow(row);
        return c;
    }

    @Override public Uri insert(Uri uri, ContentValues v) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uri, String s, String[] a) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { throw new UnsupportedOperationException(); }
}
