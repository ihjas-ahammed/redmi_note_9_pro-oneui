package dev.local.macros;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.util.Arrays;
import java.util.List;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.view.ViewGroup;

/** Record / play / delete macros. A floating pill (Floater) shows the countdown and the Stop button. */
public class Main extends Activity {
    static final int BG = 0xFF101114, CARD = 0xFF1D1F23, TEXT = 0xFFF6F7FA, DIM = 0xFFB1B6BF,
            RED = 0xFFFF8177, GREEN = 0xFF84E4B5;
    LinearLayout list, phraseList, scripts;
    final Scripts editor = new Scripts(this);
    EditText name;
    String appPkg, appAct, appLabel;
    boolean appStay; // no app: act on whatever is on screen, without going Home
    TextView appTile;
    CheckBox fresh;
    TextView countTxt;
    final Handler ui = new Handler(Looper.getMainLooper());

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    static GradientDrawable round(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(radius);
        return g;
    }

    TextView label(String t, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(size); v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    static final int SURFACE = 0xFF292B30, INK = 0xFF10251B;
    LinearLayout library, replies, keys, codes;
    TextView keysTab, codesTab;
    private final Guide guide = new Guide(this);
    final KeyPanel keyPanel = new KeyPanel(this);
    TextView macrosTab, repliesTab, libraryTitle;
    ScrollView page;

    TextView button(String t, int color, int textColor) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(t);
        b.setTextColor(textColor);
        b.setTextSize(15);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setMinWidth(0); b.setMinimumWidth(0);
        b.setMinHeight(dp(48));
        b.setPadding(dp(14), dp(8), dp(14), dp(8));
        b.setStateListAnimator(null);
        b.setBackgroundTintList(null);
        b.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x33888888), round(color, dp(15)), null));
        return b;
    }

    LinearLayout column() {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        return v;
    }

    LinearLayout line() {
        LinearLayout v = new LinearLayout(this);
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }

    LinearLayout panel() {
        LinearLayout v = column();
        v.setPadding(dp(16), dp(16), dp(16), dp(16));
        v.setBackground(round(CARD, dp(22)));
        return v;
    }

    LinearLayout.LayoutParams below(int gap) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(gap);
        return p;
    }

    LinearLayout.LayoutParams weight(int left) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.leftMargin = dp(left);
        return p;
    }

    TextView caption(String text) {
        TextView v = label(text, 13, DIM, false);
        v.setLineSpacing(dp(2), 1);
        return v;
    }

    EditText field(String value, String hint, boolean digits) {
        EditText f = new EditText(this);
        f.setSingleLine();
        f.setInputType(digits ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT);
        f.setTextSize(16); f.setTextColor(TEXT); f.setHintTextColor(DIM);
        f.setHint(hint); f.setText(value);
        f.setPadding(dp(14), dp(12), dp(14), dp(12));
        f.setMinHeight(dp(48));
        f.setBackground(round(SURFACE, dp(13)));
        return f;
    }

    Switch toggle(String text, boolean value) {
        Switch s = new Switch(this);
        s.setText(text); s.setTextColor(TEXT); s.setTextSize(15);
        s.setMinHeight(dp(48)); s.setSwitchPadding(dp(10));
        s.setChecked(value);
        int[][] states = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new android.content.res.ColorStateList(states, new int[]{GREEN, DIM}));
        s.setTrackTintList(new android.content.res.ColorStateList(states, new int[]{0xFF285544, 0xFF44484F}));
        return s;
    }

    void selectPage(int index) {
        boolean showReplies = index == 1;
        keys.setVisibility(index == 2 ? View.VISIBLE : View.GONE);
        library.setVisibility(index != 0 ? View.GONE : View.VISIBLE);
        replies.setVisibility(showReplies ? View.VISIBLE : View.GONE);
        codes.setVisibility(index == 3 ? View.VISIBLE : View.GONE);
        if (index == 3) guide.refresh();
        TextView[] tabs = {macrosTab, repliesTab, keysTab, codesTab};
        for (TextView tab : tabs) {
            boolean selected = tab == tabs[index];
            tab.setSelected(selected);
            tab.setTextColor(selected ? TEXT : DIM);
            tab.setBackground(round(selected ? 0xFF383B41 : Color.TRANSPARENT, dp(14)));
        }
        page.scrollTo(0, 0);
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        LinearLayout root = column();
        root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets safe = insets.getInsets(android.view.WindowInsets.Type.systemBars()
                    | android.view.WindowInsets.Type.displayCutout());
            v.setPadding(safe.left + dp(18), safe.top + dp(16), safe.right + dp(18), safe.bottom);
            return insets;
        });
        LinearLayout header = line();
        header.addView(label("Tap Macros", 26, TEXT, true), weight(0));
        TextView add = button("+  New", GREEN, INK);
        add.setContentDescription("New macro");
        add.setOnClickListener(v -> newMacro());
        header.addView(add);
        root.addView(header);
        LinearLayout tabs = line();
        tabs.setPadding(dp(4), dp(4), dp(4), dp(4));
        tabs.setBackground(round(CARD, dp(18)));
        macrosTab = button("Macros", CARD, TEXT);
        repliesTab = button("Replies", CARD, DIM);
        keysTab = button("Keys", CARD, DIM);
        codesTab = button("Codes", CARD, DIM);
        for (TextView t : new TextView[]{macrosTab, repliesTab, keysTab, codesTab}) { t.setPadding(dp(4), dp(8), dp(4), dp(8)); t.setMaxLines(1); }
        tabs.addView(macrosTab, weight(0)); tabs.addView(repliesTab, weight(4));
        tabs.addView(keysTab, weight(4)); tabs.addView(codesTab, weight(4));
        codesTab.setOnClickListener(v -> selectPage(3));
        macrosTab.setOnClickListener(v -> selectPage(0));
        repliesTab.setOnClickListener(v -> selectPage(1));
        keysTab.setOnClickListener(v -> selectPage(2));
        root.addView(tabs, below(18));

        page = new ScrollView(this);
        page.setVerticalScrollBarEnabled(false);
        LinearLayout body = column();
        body.setPadding(0, dp(18), 0, dp(24));
        page.addView(body);
        root.addView(page, new LinearLayout.LayoutParams(-1, 0, 1));
        library = column(); replies = column();
        body.addView(library); body.addView(replies);
        keys = column(); body.addView(keys); keyPanel.build();
        codes = column(); body.addView(codes); guide.build(codes);
        libraryTitle = label("", 14, DIM, true);
        scripts = column();
        library.addView(scripts);
        library.addView(libraryTitle, below(20));
        list = column();
        library.addView(list, below(10));

        LinearLayout quick = panel();
        quick.addView(label("Quick replies", 19, TEXT, true));
        quick.addView(caption("Save up to 10 sets of 10 replies. Dial 00 on the watch to switch sets."), below(6));
        TextView edit = button("Edit replies", SURFACE, TEXT);
        edit.setOnClickListener(v -> quickReplies());
        quick.addView(edit, below(14));
        replies.addView(quick);
        LinearLayout phrases = panel();
        phrases.addView(label("Saved phrases", 19, TEXT, true));
        phrases.addView(caption("Dial 000 followed by a code to put that phrase first in your next set. Tap a phrase to edit it."), below(6));
        phraseList = column();
        phrases.addView(phraseList, below(12));
        TextView plus = button("+  Add phrase", SURFACE, TEXT);
        plus.setOnClickListener(v -> phraseDialog(null));
        phrases.addView(plus, below(8));
        replies.addView(phrases, below(14));
        showPhrases();
        selectPage(b != null ? b.getInt("page") : (getIntent().getBooleanExtra("codes", false) ? 3 : getIntent().getBooleanExtra("keys", false) ? 2 : 0));
        setContentView(root);
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("page", keys.getVisibility() == View.VISIBLE ? 2 : replies.getVisibility() == View.VISIBLE ? 1 : 0);
        super.onSaveInstanceState(state);
    }

    ScrollView form(LinearLayout box) {
        box.setPadding(dp(22), dp(6), dp(22), dp(14));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        return scroll;
    }

    void newMacro() {
        LinearLayout box = column();
        name = field("", "Macro name (optional)", false);
        box.addView(name);
        appPkg = null; appAct = null; appLabel = null; appStay = false;
        appTile = button("", SURFACE, TEXT);
        appTile.setCompoundDrawablePadding(dp(10));
        appTile.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        appTile.setOnClickListener(v -> pickApp());
        fresh = new CheckBox(this);
        fresh.setText("Restart app first (untick to resume it)");
        fresh.setTextColor(TEXT); fresh.setChecked(true); fresh.setMinHeight(dp(48));
        showApp();
        box.addView(caption("Start from"), below(14));
        box.addView(appTile, below(5));
        box.addView(fresh);
        LinearLayout cr = line();
        TextView minus = button("−", SURFACE, TEXT), plus = button("+", SURFACE, TEXT);
        minus.setContentDescription("Shorten countdown"); plus.setContentDescription("Lengthen countdown");
        countTxt = label(countdown() + " s", 15, TEXT, true);
        countTxt.setGravity(Gravity.CENTER); countTxt.setMinWidth(dp(48));
        minus.setOnClickListener(v -> setCountdown(countdown() - 1));
        plus.setOnClickListener(v -> setCountdown(countdown() + 1));
        cr.addView(label("Countdown", 15, TEXT, false), weight(0));
        cr.addView(minus, dp(48), dp(48)); cr.addView(countTxt); cr.addView(plus, dp(48), dp(48));
        box.addView(cr, below(12));
        box.addView(caption("Tap Stop on the floating control to save. Set a dial code and watch audio after recording."), below(14));
        TextView rec = button("●  Start recording", RED, 0xFF260502);
        box.addView(rec, below(16));
        AlertDialog dialog = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("New macro").setView(form(box)).setNegativeButton("Cancel", null).create();
        rec.setOnClickListener(v -> {
            String n = name.getText().toString().trim().replaceAll("[^A-Za-z0-9_-]", "_");
            if (n.isEmpty()) n = "macro";
            String base = n; int k = 2;
            while (Floater.taken(this, n)) n = base + "_" + k++;
            if (!writeMeta(n)) return;
            dialog.dismiss();
            selectPage(0);
            start("record", n);
        });
        dialog.show();
    }

    // ---- saved phrases: files/phrases.txt, one "code=text" per line (the dialler app reads it as root)
    File phraseFile() { return new File(getFilesDir(), "phrases.txt"); }

    java.util.LinkedHashMap<String, String> readPhrases() {
        java.util.LinkedHashMap<String, String> m = new java.util.LinkedHashMap<>();
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(new FileInputStream(phraseFile()), "UTF-8"))) {
            String l; while ((l = r.readLine()) != null) { int i = l.indexOf('='); if (i > 0) m.put(l.substring(0, i), l.substring(i + 1)); }
        } catch (Exception e) { /* none yet */ }
        return m;
    }

    void writePhrases(java.util.Map<String, String> m) {
        try (java.io.OutputStreamWriter w = new java.io.OutputStreamWriter(new java.io.FileOutputStream(phraseFile()), "UTF-8")) {
            for (java.util.Map.Entry<String, String> e : m.entrySet()) w.write(e.getKey() + "=" + e.getValue() + "\n");
        } catch (Exception e) { Toast.makeText(this, "Could not save: " + e, Toast.LENGTH_LONG).show(); }
        phraseFile().setReadable(true, false);
        getFilesDir().setExecutable(true, false);
        new Thread(() -> { try { AdbShell.run("chmod 644 " + phraseFile().getAbsolutePath()); } catch (Exception e) { /* root reads it anyway */ } }).start();
    }

    void showPhrases() {
        phraseList.removeAllViews();
        java.util.Map<String, String> m = readPhrases();
        if (m.isEmpty()) {
            TextView e = label("No phrases yet.", 13, DIM, false);
            e.setPadding(0, dp(4), 0, dp(4));
            phraseList.addView(e);
        }
        for (java.util.Map.Entry<String, String> en : m.entrySet()) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            row.setBackground(round(0xFF2C2C2E, dp(14)));
            TextView chip = label("000" + en.getKey(), 13, GREEN, true);
            chip.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            chip.setPadding(0, 0, dp(12), 0);
            TextView t = label(en.getValue(), 14, TEXT, false);
            row.addView(chip); row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            final String code = en.getKey();
            row.setOnClickListener(v -> phraseDialog(code));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = dp(6);
            phraseList.addView(row, lp);
        }
    }

    void phraseDialog(final String editing) {
        final java.util.LinkedHashMap<String, String> m = readPhrases();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(8), dp(22), 0);
        final EditText code = new EditText(this);
        code.setInputType(InputType.TYPE_CLASS_NUMBER); code.setTextColor(TEXT); code.setHintTextColor(DIM);
        code.setHint("e.g. 1");
        final EditText text = new EditText(this);
        text.setTextColor(TEXT); text.setHintTextColor(DIM); text.setHint("e.g. Home for dinner, call you later");
        text.setSingleLine(); text.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if (editing != null) { code.setText(editing); text.setText(m.get(editing)); }
        else { int n = 1; while (m.containsKey(String.valueOf(n))) n++; code.setText(String.valueOf(n)); }
        final TextView hint = label("", 12, DIM, false);
        hint.setPadding(0, dp(8), 0, 0);
        android.text.TextWatcher tw = new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence a, int b, int c, int d) {}
            public void onTextChanged(CharSequence a, int b, int c, int d) {}
            public void afterTextChanged(android.text.Editable e) {
                int bytes = text.getText().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
                hint.setText("Dial 000" + code.getText() + " on the watch \u00B7 " + bytes + " / " + QR_BYTES + " bytes");
                hint.setTextColor(bytes > QR_BYTES ? RED : DIM);
            }
        };
        code.addTextChangedListener(tw); text.addTextChangedListener(tw);
        box.addView(label("Code (digits you dial after 000)", 13, DIM, false)); box.addView(code);
        box.addView(label("Phrase", 13, DIM, false)); box.addView(text); box.addView(hint);
        tw.afterTextChanged(null);
        AlertDialog.Builder b = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(editing == null ? "New phrase" : "Edit phrase").setView(box)
            .setPositiveButton("Save", (d, w) -> {
                String c = code.getText().toString().trim(), t = text.getText().toString().trim().replace("\n", " ");
                if (!c.matches("[1-9][0-9]{0,5}")) { Toast.makeText(this, "Code: 1-6 digits, not starting with 0", Toast.LENGTH_LONG).show(); return; }
                if (t.isEmpty()) { Toast.makeText(this, "Write the phrase first", Toast.LENGTH_SHORT).show(); return; }
                if (t.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > QR_BYTES) { Toast.makeText(this, "Too long for the watch, shorten it", Toast.LENGTH_LONG).show(); return; }
                if (m.containsKey(c) && !c.equals(editing)) { Toast.makeText(this, "Code " + c + " is already used by \"" + m.get(c) + "\"", Toast.LENGTH_LONG).show(); return; }
                java.util.LinkedHashMap<String, String> out = new java.util.LinkedHashMap<>();
                for (java.util.Map.Entry<String, String> e : m.entrySet()) {
                    if (e.getKey().equals(editing)) out.put(c, t); else out.put(e.getKey(), e.getValue());
                }
                if (editing == null || !m.containsKey(editing)) out.put(c, t);
                writePhrases(out); showPhrases();
            }).setNegativeButton("Cancel", null);
        if (editing != null) b.setNeutralButton("Delete", (d, w) -> { m.remove(editing); writePhrases(m); showPhrases(); });
        b.show();
    }

    static final String QR_FILE = "/data/data/dev.recmf.debug/files/quick_replies.txt";
    static final int QR_MAX = 100, QR_SET = 10, QR_BYTES = 100;
    static final String QR_SETFILE = "/data/data/dev.recmf.debug/files/qr_set";

    void quickReplies() {
        new Thread(() -> {
            String cur = "";
            try { cur = AdbShell.run("cat " + QR_FILE); } catch (Exception e) { /* none yet */ }
            final java.util.List<String> have = new java.util.ArrayList<>();
            for (String l : cur.replace("\r", "").split("\n")) if (!l.trim().isEmpty() && have.size() < QR_MAX) have.add(l.trim());
            int act = 0;
            try { act = Integer.parseInt(AdbShell.run("cat " + QR_SETFILE).replace("\r", "").trim()); } catch (Exception e) { /* first set */ }
            final int active = act;
            runOnUiThread(() -> quickRepliesDialog(have, active));
        }).start();
    }

    void quickRepliesDialog(java.util.List<String> have, int active) {
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(8), dp(22), 0);
        sv.addView(box);
        final EditText[] f = new EditText[QR_MAX];
        final TextView count = label("", 12, DIM, false);
        final TextView top = label("Dial 00 from the watch to switch to the next set of 10. Set " + (active + 1) + " is on the watch now.", 12, DIM, false);
        top.setPadding(0, 0, 0, dp(6));
        box.addView(top);
        for (int i = 0; i < QR_MAX; i++) {
            if (i % QR_SET == 0) {
                TextView h = label("SET " + (i / QR_SET + 1) + (i / QR_SET == active ? "  \u00B7 on the watch" : ""), 12, i / QR_SET == active ? GREEN : DIM, true);
                h.setPadding(0, dp(14), 0, 0); h.setLetterSpacing(0.1f);
                box.addView(h);
            }
            f[i] = new EditText(this);
            f[i].setHint("Reply " + (i + 1)); f[i].setHintTextColor(DIM); f[i].setTextColor(TEXT);
            f[i].setSingleLine(); f[i].setText(i < have.size() ? have.get(i) : "");
            f[i].addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence a, int b, int c, int d) {}
                public void onTextChanged(CharSequence a, int b, int c, int d) {}
                public void afterTextChanged(android.text.Editable e) {
                    int n = 0; for (EditText x : f) if (!x.getText().toString().trim().isEmpty()) n++;
                    count.setText(n + " of " + QR_MAX + " used \u00B7 each up to " + QR_BYTES + " bytes (about " + QR_BYTES + " English letters)");
                }
            });
            box.addView(f[i]);
        }
        box.addView(count);
        f[0].setText(f[0].getText());
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Watch quick replies").setView(sv)
            .setPositiveButton("Save", (d, w) -> {
                StringBuilder out = new StringBuilder();
                for (EditText x : f) {
                    String t = x.getText().toString().trim().replace("\n", " ");
                    if (t.isEmpty()) continue;
                    if (t.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > QR_BYTES) {
                        Toast.makeText(this, "\"" + t.substring(0, Math.min(12, t.length())) + "...\" is too long, shorten it", Toast.LENGTH_LONG).show(); return;
                    }
                    out.append(t).append('\n');
                }
                final String text = out.toString();
                new Thread(() -> {
                    String msg;
                    try {
                        File tmp = new File(getFilesDir(), "qr.txt");
                        try (java.io.FileOutputStream o = new java.io.FileOutputStream(tmp)) { o.write(text.getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
                        String r = AdbShell.run("test -f " + QR_FILE + " && cat " + tmp.getAbsolutePath() + " > " + QR_FILE + " && echo ok");
                        msg = r.contains("ok") ? "Saved. The watch updates in a few seconds." : "Open reCMF once first, then try again.";
                    } catch (Exception e) { msg = "Could not save: " + e; }
                    final String m = msg;
                    runOnUiThread(() -> Toast.makeText(this, m, Toast.LENGTH_LONG).show());
                }).start();
            }).setNegativeButton("Cancel", null).show();
    }

    int countdown() { return getSharedPreferences("ui", MODE_PRIVATE).getInt("countdown", 3); }

    void setCountdown(int v) {
        v = Math.max(0, Math.min(30, v));
        getSharedPreferences("ui", MODE_PRIVATE).edit().putInt("countdown", v).apply();
        countTxt.setText(v + " s");
    }

    static final String WATCH = "Switch to watch audio";

    static final String MIC_HINT = "Requests the CMF mic for voice apps. The app needs mic access and must support Bluetooth input.";

    Switch guardSwitch(java.util.Properties m) {
        return toggle("Block user taps · Experimental", "1".equals(m.getProperty(TouchGuard.OPTION)));
    }
    static final String GUARD_HINT = "Single-finger replay only. Press Volume Down or Power on the phone to stop. This also blocks floating controls.";

    Switch micSwitch(java.util.Properties m) {
        return toggle("Use watch microphone", "1".equals(m.getProperty(WatchAudio.MIC)));
    }

    boolean saveCode(String n, EditText num, java.util.Properties m, boolean required) {
        String code = num.getText().toString().trim();
        if (code.isEmpty() && required) {
            num.setError("Add a dial code to use watch audio"); num.requestFocus(); return false;
        }
        if (!code.isEmpty()) {
            if (!WatchScript.validCode(code)) {
                num.setError("Use 1–8 digits. Codes 1–6 and the 00 prefix are reserved.");
                num.requestFocus(); return false;
            }
            String[] all = dir().list((dd, f) -> f.endsWith(".meta"));
            if (all != null) for (String f : all) {
                String other = f.substring(0, f.length() - 5);
                if (!other.equals(n) && code.equals(Floater.readMeta(this, other).getProperty("number"))) {
                    num.setError("Already used by " + other); num.requestFocus(); return false;
                }
            }
            m.setProperty("number", code);
        } else m.remove("number");
        return true;
    }

    void settings(String n, boolean enableAudio) {
        java.util.Properties m = Floater.readMeta(this, n);
        LinearLayout box = column();
        EditText num = field(m.getProperty("number", ""), "Optional dial code", true);
        num.setContentDescription("Watch dial code");
        box.addView(label("Watch dial code", 15, TEXT, true));
        box.addView(num, below(6));
        Switch audio = toggle(WATCH, enableAudio || "1".equals(m.getProperty(WatchAudio.OPTION)));
        box.addView(audio, below(8));
        box.addView(caption("Start from the CMF watch. The link stays open after the last tap until music or a voice note finishes."));
        Switch mic = micSwitch(m);
        mic.setEnabled(audio.isChecked());
        audio.setOnCheckedChangeListener((button, enabled) -> {
            mic.setEnabled(enabled);
            if (!enabled) mic.setChecked(false);
        });
        box.addView(mic, below(6));
        box.addView(caption(MIC_HINT));
        box.addView(label("Playback", 15, TEXT, true), below(18));
        EditText cd = field(m.getProperty("countdown", "3"), "3", true);
        cd.setContentDescription("Phone countdown in seconds");
        LinearLayout row = line();
        row.addView(caption("Phone countdown (s)"), weight(0));
        row.addView(cd, new LinearLayout.LayoutParams(dp(70), -2));
        box.addView(row, below(8));
        Spinner sp = new Spinner(this);
        String[] speeds = {"0.5", "1", "1.5", "2", "3"};
        sp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"0.5× slower", "1× normal", "1.5×", "2×", "3× fastest"}));
        sp.setSelection(1);
        for (int i = 0; i < speeds.length; i++)
            if (speeds[i].equals(m.getProperty("speed"))) sp.setSelection(i);
        sp.setContentDescription("Replay speed");
        sp.setMinimumHeight(dp(48));
        LinearLayout speedRow = line();
        speedRow.addView(caption("Speed"), weight(0));
        speedRow.addView(sp);
        box.addView(speedRow, below(4));
        Switch resume = toggle("Resume app without restarting", "0".equals(m.getProperty("fresh")));
        if (m.getProperty("pkg") != null) {
            box.addView(resume, below(10));
            box.addView(caption("If the app is already in front, the action runs straight away."));
        }
        Switch here = toggle("Run on current screen (don't go Home)", "1".equals(m.getProperty("stay")));
        if (m.getProperty("pkg") == null) box.addView(here, below(10));
        Switch block = guardSwitch(m);
        box.addView(block, below(10));
        box.addView(caption(GUARD_HINT));
        box.addView(label("When finished", 15, TEXT, true), below(14));
        Switch close = toggle("Close app and go Home", "1".equals(m.getProperty("autoclose")));
        Switch off = toggle("Turn off screen", "1".equals(m.getProperty("screenoff")));
        box.addView(close); box.addView(off);
        AlertDialog dialog = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(n.replace('_', ' ')).setView(form(box))
                .setPositiveButton("Save", null).setNegativeButton("Cancel", null)
                .setNeutralButton("Delete", null).create();
        dialog.show();
        Button delete = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
        delete.setTextColor(RED);
        delete.setOnClickListener(v -> new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Delete “" + n.replace('_', ' ') + "”?")
                .setMessage("This removes the recording and its watch dial code.")
                .setPositiveButton("Delete", (d, w) -> {
                    String used = editor.using(n);
                    if (used != null) {
                        Toast.makeText(this, "Unlink this recording from " + used + " first", Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (new File(dir(), n + ".mac").delete()) {
                        new File(dir(), n + ".meta").delete();
                        dialog.dismiss();
                        refresh();
                    } else Toast.makeText(this, "Could not delete this macro", Toast.LENGTH_SHORT).show();
                }).setNegativeButton("Cancel", null).show());
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (!saveCode(n, num, m, audio.isChecked())) return;
            String seconds = cd.getText().toString().trim();
            if (seconds.isEmpty()) seconds = "3";
            if (!seconds.matches("[0-9]{1,2}") || Integer.parseInt(seconds) > 30) {
                cd.setError("Enter 0–30 seconds"); cd.requestFocus(); return;
            }
            m.setProperty("countdown", seconds);
            if (m.getProperty("pkg") != null) m.setProperty("fresh", resume.isChecked() ? "0" : "1");
            else m.setProperty("stay", here.isChecked() ? "1" : "0");
            m.setProperty(TouchGuard.OPTION, block.isChecked() ? "1" : "0");
            m.setProperty("speed", speeds[sp.getSelectedItemPosition()]);
            m.setProperty("autoclose", close.isChecked() ? "1" : "0");
            m.setProperty("screenoff", off.isChecked() ? "1" : "0");
            m.setProperty(WatchAudio.OPTION, audio.isChecked() ? "1" : "0");
            m.setProperty(WatchAudio.MIC, audio.isChecked() && mic.isChecked() ? "1" : "0");
            if (Floater.writeMeta(this, n, m)) {
                dialog.dismiss();
                refresh();
            }
        });
        if (enableAudio) num.requestFocus();
    }

    void showApp() {
        if (appPkg == null) {
            appTile.setText((appStay ? "Current screen (no app)" : "Home screen") + "  \u25BE");
            appTile.setCompoundDrawables(null, null, null, null);
            fresh.setVisibility(View.GONE);
        } else {
            appTile.setText(appLabel + "  \u25BE");
            try {
                Drawable d = getPackageManager().getApplicationIcon(appPkg);
                d.setBounds(0, 0, dp(28), dp(28));
                appTile.setCompoundDrawables(d, null, null, null);
            } catch (Exception ignored) { }
            fresh.setVisibility(View.VISIBLE);
        }
    }

    void pickApp() {
        PackageManager pm = getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        final List<ResolveInfo> apps = pm.queryIntentActivities(q, 0);
        java.util.Collections.sort(apps, (x, y) -> x.loadLabel(pm).toString().compareToIgnoreCase(y.loadLabel(pm).toString()));
        final ListView lv = new ListView(this);
        lv.setAdapter(new BaseAdapter() {
            public int getCount() { return apps.size() + 2; }
            public Object getItem(int i) { return null; }
            public long getItemId(int i) { return i; }
            public View getView(int i, View c, ViewGroup parent) {
                TextView t = new TextView(Main.this);
                t.setTextSize(16); t.setTextColor(TEXT);
                t.setPadding(dp(18), dp(10), dp(18), dp(10));
                t.setCompoundDrawablePadding(dp(14));
                t.setGravity(Gravity.CENTER_VERTICAL);
                if (i < 2) {
                    t.setText(i == 0 ? "No app \u00B7 stay on current screen" : "No app \u00B7 start from Home");
                    t.setCompoundDrawables(null, null, null, null);
                    t.setMinHeight(dp(52));
                    return t;
                }
                ResolveInfo r = apps.get(i - 2);
                t.setText(r.loadLabel(pm));
                Drawable d = r.loadIcon(pm);
                d.setBounds(0, 0, dp(36), dp(36));
                t.setCompoundDrawables(d, null, null, null);
                return t;
            }
        });
        final AlertDialog dlg = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("App to open").setView(lv).setNegativeButton("Cancel", null).create();
        lv.setOnItemClickListener((p, v, i, id) -> {
            appStay = i == 0;
            if (i < 2) { appPkg = null; appAct = null; appLabel = null; }
            else {
                ResolveInfo r = apps.get(i - 2);
                appPkg = r.activityInfo.packageName; appAct = r.activityInfo.name; appLabel = r.loadLabel(pm).toString();
            }
            showApp();
            dlg.dismiss();
        });
        dlg.show();
    }

    boolean writeMeta(String n) {
        java.util.Properties p = new java.util.Properties();
        if (appPkg == null) {
            p.setProperty("fresh", "1");
            if (appStay) p.setProperty("stay", "1");
            return Floater.writeMeta(this, n, p);
        }
        p.setProperty("pkg", appPkg); p.setProperty("act", appAct); p.setProperty("label", appLabel);
        p.setProperty("fresh", fresh.isChecked() ? "1" : "0");
        return Floater.writeMeta(this, n, p);
    }

    File dir() { return Floater.macroDir(this); }

    /** Grants the overlay permission through root if needed, starts the pill, and goes Home. */
    void start(final String mode, final String n) {
        if (Floater.running) { Toast.makeText(this, "Already running", Toast.LENGTH_SHORT).show(); return; }
        new Thread(() -> {
            try {
                if (!Settings.canDrawOverlays(this)) AdbShell.run("appops set " + getPackageName() + " SYSTEM_ALERT_WINDOW allow");
            } catch (Exception e) {
                ui.post(() -> Toast.makeText(this, "Root (adb) not reachable: " + e.getMessage(), Toast.LENGTH_LONG).show());
                return;
            }
            ui.post(() -> {
                if (!Settings.canDrawOverlays(this)) { Toast.makeText(this, "Overlay permission missing", Toast.LENGTH_LONG).show(); return; }
                Intent request = new Intent(this, Floater.class).putExtra("mode", mode).putExtra("name", n).putExtra("count", countdown());
                if (mode.equals("group") && appPkg != null) {
                    request.putExtra("pkg", appPkg).putExtra("act", appAct).putExtra("label", appLabel)
                            .putExtra("fresh", fresh.isChecked());
                }
                boolean stay = mode.equals("group") ? appPkg == null && appStay
                        : "1".equals(Floater.readMeta(this, n).getProperty("stay"));
                startService(request);
                // Current screen: just step out of the way, back to what was there before.
                if (stay) moveTaskToBack(true);
                else startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            });
        }).start();
    }

    /** Test hook: am start -n dev.local.macros/.Main --es notify "text" posts a real notification (for watch relay tests). */
    void maybeNotify(Intent i) {
        String text = i == null ? null : i.getStringExtra("notify");
        if (text == null) return;
        android.app.NotificationManager nm = getSystemService(android.app.NotificationManager.class);
        nm.createNotificationChannel(new android.app.NotificationChannel("test", "Test", android.app.NotificationManager.IMPORTANCE_HIGH));
        nm.notify(7, new android.app.Notification.Builder(this, "test").setSmallIcon(android.R.drawable.stat_notify_chat)
                .setContentTitle("Tap Macros test").setContentText(text).setCategory(android.app.Notification.CATEGORY_MESSAGE).build());
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); maybeNotify(i); if (i.getBooleanExtra("keys", false)) selectPage(2); }

    @Override protected void onPause() {
        WatchKeys.listener = null;
        super.onPause();
    }

    @Override protected void onResume() { super.onResume(); WatchKeys.listener = keyPanel::refresh; keyPanel.refresh(); refresh(); maybeNotify(getIntent()); getIntent().removeExtra("notify"); }

    static String meta(File f) {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(f)))) {
            in.readInt();
            int n = in.readInt(), touches = 0;
            long last = 0;
            for (int i = 0; i < n; i++) {
                last = in.readLong(); int type = in.readShort(), code = in.readShort(), val = in.readInt();
                if (type == 1 && code == 0x14a && val == 1) touches++;
            }
            return String.format("%.1f s · %d touch%s", last / 1e6, touches, touches == 1 ? "" : "es");
        } catch (Exception e) { return "unreadable"; }
    }

    void refresh() {
        list.removeAllViews();
        String[] files = dir().list((d, f) -> f.endsWith(".mac"));
        if (files == null) files = new String[0];
        Arrays.sort(files);
        scripts.removeAllViews();
        editor.library(scripts, files);
        int total = files.length;
        libraryTitle.setText(total == 1 ? "1 saved macro" : total + " saved macros");
        if (total == 0) {
            LinearLayout empty = panel();
            empty.addView(label("Record your first macro", 19, TEXT, true));
            empty.addView(caption("Record a sequence of taps. Replay it here or assign a code to dial from your watch."), below(8));
            TextView add = button("New macro", GREEN, INK);
            add.setOnClickListener(v -> newMacro());
            empty.addView(add, below(16));
            list.addView(empty);
            return;
        }
        for (String file : files) {
            String n = file.substring(0, file.length() - 4);
            java.util.Properties m = Floater.readMeta(this, n);
            String number = m.getProperty("number", "");
            String pkg = m.getProperty("pkg");
            boolean watch = "1".equals(m.getProperty(WatchAudio.OPTION));
            LinearLayout card = panel();
            LinearLayout title = line();
            if (pkg != null) try {
                ImageView icon = new ImageView(this);
                icon.setImageDrawable(getPackageManager().getApplicationIcon(pkg));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(40), dp(40));
                lp.rightMargin = dp(12);
                title.addView(icon, lp);
            } catch (PackageManager.NameNotFoundException ignored) {}
            LinearLayout text = column();
            TextView heading = label(n.replace('_', ' '), 19, TEXT, true);
            heading.setMaxLines(2);
            heading.setEllipsize(android.text.TextUtils.TruncateAt.END);
            text.addView(heading);
            text.addView(caption(m.getProperty("label", "1".equals(m.getProperty("stay")) ? "Current screen" : "Home screen")), below(2));
            title.addView(text, weight(0));
            card.addView(title);
            String speed = m.getProperty("speed", "1");
            card.addView(caption(meta(new File(dir(), file)) + "  ·  " + speed + "× speed"), below(12));
            String finish = "1".equals(m.getProperty("autoclose")) ? "Go Home" : "";
            if ("1".equals(m.getProperty("screenoff"))) finish += (finish.isEmpty() ? "" : "  ·  ") + "Screen off";
            if (!finish.isEmpty()) card.addView(caption(finish), below(2));
            View divider = new View(this);
            divider.setBackgroundColor(0xFF36383E);
            LinearLayout.LayoutParams div = below(14);
            div.height = dp(1);
            card.addView(divider, div);
            TextView dial = label(number.isEmpty() ? "Set up watch dial code  ›" : "Dial " + number + " on watch", 15, GREEN, true);
            dial.setGravity(Gravity.CENTER_VERTICAL);
            dial.setMinHeight(dp(48));
            dial.setOnClickListener(v -> settings(n, false));
            card.addView(dial);
            Switch audio = toggle(WATCH, watch);
            card.addView(audio);
            TextView hint = caption(watch ? "Waits for playback to finish before ending the watch link."
                    : "Keep the watch link open for music and voice notes.");
            card.addView(hint);
            audio.setOnClickListener(v -> {
                if (audio.isChecked() && number.isEmpty()) {
                    audio.setChecked(false);
                    settings(n, true);
                    return;
                }
                m.setProperty(WatchAudio.OPTION, audio.isChecked() ? "1" : "0");
                if (!audio.isChecked()) m.remove(WatchAudio.MIC);
                Floater.writeMeta(this, n, m);
                refresh();
            });
            if (watch) {
                Switch mic = micSwitch(m);
                mic.setOnClickListener(v -> {
                    m.setProperty(WatchAudio.MIC, mic.isChecked() ? "1" : "0");
                    if (!Floater.writeMeta(this, n, m)) refresh();
                });
                card.addView(mic, below(6));
            }
            LinearLayout actions = line();
            TextView cfg = button("Settings", SURFACE, TEXT);
            cfg.setOnClickListener(v -> settings(n, false));
            TextView play = button(watch ? "Play on phone" : "▶  Play", GREEN, INK);
            play.setOnClickListener(v -> start("play", n));
            actions.addView(cfg, weight(0));
            actions.addView(play, weight(10));
            card.addView(actions, below(16));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = dp(14);
            list.addView(card, lp);
        }
    }
}
