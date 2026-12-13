import android.database.sqlite.SQLiteDatabase;

/**
 * Moves one Android Keystore key entry between app uids, taking it from a backup copy of
 * persistent.sqlite (OLD) and putting it into the live database (LIVE) under the new uid.
 * Needed because a full uninstall deletes the app's keystore keys and a reinstall gets a new uid.
 * usage: KsMove LIVE OLD ALIAS OLDUID NEWUID
 * Runs in one transaction. Run as root, with the app stopped.
 */
public class KsMove {
    public static void main(String[] a) throws Exception {
        String live = a[0], old = a[1], alias = a[2];
        long oldUid = Long.parseLong(a[3]), newUid = Long.parseLong(a[4]);
        SQLiteDatabase db = SQLiteDatabase.openDatabase(live, null, SQLiteDatabase.OPEN_READWRITE);
        db.execSQL("ATTACH DATABASE '" + old + "' AS old");
        long oldId = one(db, "SELECT id FROM old.keyentry WHERE domain=0 AND namespace=" + oldUid + " AND alias='" + alias + "'");
        db.beginTransaction();
        try {
            // remove whatever the freshly installed app created under the new uid
            android.database.Cursor c = db.rawQuery("SELECT id FROM main.keyentry WHERE domain=0 AND namespace=" + newUid + " AND alias='" + alias + "'", null);
            while (c.moveToNext()) {
                long id = c.getLong(0);
                db.execSQL("DELETE FROM main.blobmetadata WHERE blobentryid IN (SELECT id FROM main.blobentry WHERE keyentryid=" + id + ")");
                db.execSQL("DELETE FROM main.blobentry WHERE keyentryid=" + id);
                db.execSQL("DELETE FROM main.keyparameter WHERE keyentryid=" + id);
                db.execSQL("DELETE FROM main.keymetadata WHERE keyentryid=" + id);
                db.execSQL("DELETE FROM main.keyentry WHERE id=" + id);
                System.out.println("removed new key " + id);
            }
            c.close();
            db.execSQL("INSERT INTO main.keyentry SELECT id,key_type,domain," + newUid + ",alias,state,km_uuid FROM old.keyentry WHERE id=" + oldId);
            android.database.Cursor b = db.rawQuery("SELECT id,subcomponent_type,blob,state FROM old.blobentry WHERE keyentryid=" + oldId, null);
            int blobs = 0;
            while (b.moveToNext()) {
                long ob = b.getLong(0);
                android.content.ContentValues v = new android.content.ContentValues();
                v.put("subcomponent_type", b.getInt(1));
                v.put("keyentryid", oldId);
                v.put("blob", b.getBlob(2));
                v.put("state", b.getInt(3));
                long nb = db.insertOrThrow("main.blobentry", null, v);
                db.execSQL("INSERT INTO main.blobmetadata(blobentryid,tag,data) SELECT " + nb + ",tag,data FROM old.blobmetadata WHERE blobentryid=" + ob);
                blobs++;
            }
            b.close();
            db.execSQL("INSERT INTO main.keyparameter SELECT * FROM old.keyparameter WHERE keyentryid=" + oldId);
            db.execSQL("INSERT INTO main.keymetadata SELECT * FROM old.keymetadata WHERE keyentryid=" + oldId);
            long n = one(db, "SELECT count(*) FROM main.keyentry WHERE domain=0 AND namespace=" + newUid + " AND alias='" + alias + "'");
            if (n != 1 || blobs != 1) throw new IllegalStateException("unexpected: entries=" + n + " blobs=" + blobs);
            db.setTransactionSuccessful();
            System.out.println("moved key " + oldId + " from uid " + oldUid + " to " + newUid);
        } finally {
            db.endTransaction();
        }
        db.close();
    }

    static long one(SQLiteDatabase db, String q) {
        android.database.Cursor c = db.rawQuery(q, null);
        try { if (!c.moveToFirst()) throw new IllegalStateException("no row: " + q); return c.getLong(0); } finally { c.close(); }
    }
}
