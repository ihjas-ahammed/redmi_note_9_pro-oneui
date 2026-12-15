package dev.local.watchrecorder;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.database.Cursor;
import android.provider.MediaStore;
import java.text.DateFormat;
import java.util.Date;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.util.Locale;

public class Main extends Activity {
    static final int WHITE = 0xfffafafa, DIM = 0xffaeaeb4, RED = 0xffff6256;

    int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    TextView label(String s, int size, int color) {
        TextView v = new TextView(this);
        v.setText(s); v.setTextColor(color); v.setTextSize(size);
        v.setGravity(Gravity.CENTER);
        return v;
    }
    Button button(String s, int color, int text) {
        Button b = new Button(this);
        b.setText(s); b.setTextSize(16); b.setAllCaps(false); b.setTextColor(text);
        GradientDrawable g = new GradientDrawable();g.setCornerRadius(dp(28));g.setColor(color);
        b.setBackgroundTintList(null); b.setBackground(g);
        return b;
    }
    @Override protected void onResume() {
        super.onResume();
        if (!(this instanceof Playback)) library();
    }

    LinearLayout layout() {
        LinearLayout box = new LinearLayout(this);
        box.setBackgroundColor(0xff101012); box.setGravity(Gravity.CENTER);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(dp(24), i.top+dp(26), dp(24), i.bottom+dp(30)); return insets;
        });
        TextView title = label("Watch Recorder", 22, WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        return box;
    }

    private void play(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"audio/mp4")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
        } catch (Exception e) {
            Toast.makeText(this,"Cannot open recording",Toast.LENGTH_LONG).show();
        }
    }

    static final Uri AUDIO = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
    private static final String SAVED = "owner_package_name=? AND is_pending=0 AND is_trashed=0";

    Cursor recordings() {
        return getContentResolver().query(AUDIO, new String[]{"_id", "date_added", "duration", "_display_name"},
                SAVED,
                new String[]{getPackageName()}, "date_added DESC, _id DESC");
    }

    private void share(Uri item) {
        Intent send = new Intent(Intent.ACTION_SEND).setType("audio/mp4")
                .putExtra(Intent.EXTRA_STREAM, item)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(ClipData.newRawUri("Watch recording", item));
        try {
            startActivity(Intent.createChooser(send, "Share recording"));
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, "Cannot share this recording", Toast.LENGTH_LONG).show();
        }
    }

    private void confirmDelete(Uri item, String name) {
        new AlertDialog.Builder(this)
                .setTitle("Delete recording?")
                .setMessage(name + " will be permanently deleted from this phone.")
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    boolean deleted;
                    try {
                        deleted = getContentResolver().delete(item, SAVED, new String[]{getPackageName()}) == 1;
                    } catch (RuntimeException e) {
                        deleted = false;
                    }
                    Toast.makeText(this, deleted ? "Recording deleted" : "Could not delete recording",
                            Toast.LENGTH_SHORT).show();
                    library(); // Playback codes follow the newest ten remaining recordings.
                }).show();
    }

    private void actions(View anchor, Uri item, String name) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add("Share").setOnMenuItemClickListener(action -> {
            share(item);
            return true;
        });
        menu.getMenu().add("Delete").setOnMenuItemClickListener(action -> {
            confirmDelete(item, name);
            return true;
        });
        menu.show();
    }

    private void library() {
        LinearLayout box = layout();
        TextView guide = label("Dial 45 on the watch", 23, WHITE);
        guide.setTypeface(Typeface.DEFAULT_BOLD);
        guide.setPadding(0, dp(40), 0, dp(6));
        box.addView(guide);
        box.addView(label("Mute to pause  ·  Hang up to save",15,DIM));
        box.addView(label("Playback codes 450–459  ·  Newest first",15,DIM));
        TextView section = label("Recordings",16,RED);
        section.setGravity(Gravity.START);
        section.setPadding(0,dp(40),0,dp(14));
        box.addView(section,-1,-2);
        ScrollView scroll = new ScrollView(this);
        LinearLayout items = new LinearLayout(this);
        items.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(items);
        box.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(box);
        DateFormat format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        try (Cursor cursor = recordings()) {
            if (cursor != null) while (cursor.moveToNext()) {
                Uri item = ContentUris.withAppendedId(AUDIO, cursor.getLong(0));
                String date = format.format(new Date(cursor.getLong(1)*1000L));
                long seconds = cursor.getLong(2)/1000;
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(12),dp(8),dp(4),dp(8));
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(0xff222226);bg.setCornerRadius(dp(18));row.setBackground(bg);
                String code = cursor.getPosition() < 10 ? "45" + cursor.getPosition() : "▶";
                LinearLayout details = new LinearLayout(this);
                details.setGravity(Gravity.CENTER_VERTICAL);
                details.setMinimumHeight(dp(48));
                row.addView(details,new LinearLayout.LayoutParams(0,-2,1));
                details.addView(label(code, 16, RED),dp(38),-2);
                TextView when = label(date,15,WHITE);
                when.setGravity(Gravity.START);when.setPadding(dp(10),0,dp(6),0);
                details.addView(when,new LinearLayout.LayoutParams(0,-2,1));
                String duration = String.format(Locale.US,"%02d:%02d",seconds/60,seconds%60);
                details.addView(label(duration,14,DIM));
                details.setOnClickListener(v -> play(item));
                details.setContentDescription("Play " + date + ", " + duration + ", " + code);
                String name = cursor.getString(3);
                Button more = button("⋮", Color.TRANSPARENT, WHITE);
                more.setTextSize(24);
                more.setPadding(0,0,0,0);
                more.setContentDescription("More options for " + name);
                more.setOnClickListener(v -> actions(v, item, name));
                row.addView(more,dp(48),dp(48));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
                lp.bottomMargin=dp(10);items.addView(row,lp);
            }
            if (items.getChildCount()==0) items.addView(label("Your first watch recording will appear here.",15,DIM));
        } catch (Exception e) { items.addView(label("Open Recordings / Voice Recorder in My Files.",15,DIM)); }
        box.addView(label("Recordings / Voice Recorder",13,DIM));
    }

}
