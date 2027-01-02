package dev.local.macros;

import ai.meta.miles.api.MilesApi;
import android.app.AlertDialog;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.view.KeyEvent;
import android.view.View;
import android.widget.*;
import java.util.*;

import static dev.local.macros.Main.*;

final class KeyPanel {
    private final Main a;
    private TextView state, recent, test, run, stop, miles;
    private LinearLayout rows;
    private final Map<String,String> actions = new LinkedHashMap<>();
    private final Map<Integer,TextView> buttons = new LinkedHashMap<>();

    KeyPanel(Main activity) { a = activity; }

    /** Hidden entries for the watch's own dial codes, by name: {code, key, value}. */
    static Map<String,String[]> dialCodes() {
        Map<String,String[]> all = new LinkedHashMap<>();
        all.put("Watch_Keys_Toggle", new String[]{"9", "keys", "1"});
        all.put("Watch_Scroll_Mode", new String[]{"66", "cursor", "1"});
        all.put("Watch_WhatsApp", new String[]{"662", "cursor", "whatsapp"});
        all.put("Watch_WhatsApp_Search", new String[]{"6621", "cursor", "search"});
        all.put("Watch_Claude", new String[]{"663", "cursor", "claude"});
        all.put("Watch_Reply_Mode", new String[]{"33", "reply", "1"});
        all.put("Watch_Books_Mode", new String[]{"44", "books", "1"});
        all.put("Watch_Spotify_Mode", new String[]{"661", "spotify", "1"});
        all.put("Watch_Miles_Mode", new String[]{"11", "miles", "1"});
        all.put("Watch_Water", new String[]{"664", "water", "1"});
        all.put("Watch_Photo", new String[]{"77", "photo", "0"});
        all.put("Watch_Photo_Clear", new String[]{"770", "photo", "clear"});
        for (int n = 1; n <= 9; n++) { // 771 the newest picture, 772 the one before; one more digit zooms in there
            all.put("Watch_Photo_" + n, new String[]{"77" + n, "photo", String.valueOf(n - 1)});
            for (int place : new int[]{2, 4, 5, 6, 8})
                all.put("Watch_Photo_" + n + "_" + place, new String[]{"77" + n + place, "photo", n - 1 + "/" + place});
        }
        return all;
    }

    /** Writes only what is missing or different. They replace anything older on the same code. */
    private void addDialCodes() {
        Map<String,String[]> all = dialCodes();
        java.util.Set<String> codes = new java.util.HashSet<>();
        for (String[] c : all.values()) codes.add(c[0]);
        String[] files = a.dir().list((d, f) -> f.endsWith(".meta"));
        java.util.Set<String> fine = new java.util.HashSet<>();
        if (files != null) for (String f : files) {
            String n = f.substring(0, f.length() - 5);
            java.util.Properties old = Floater.readMeta(a, n);
            String[] mine = all.get(n);
            if (mine != null) {
                if (old.size() == 2 && mine[0].equals(old.getProperty("number")) && mine[2].equals(old.getProperty(mine[1]))) fine.add(n);
            } else if (old.containsKey("photo")) new java.io.File(a.dir(), f).delete(); // codes of version 7.1
            else if (codes.contains(old.getProperty("number", ""))) {
                old.remove("number");
                Floater.writeMeta(a, n, old);
            }
        }
        for (Map.Entry<String,String[]> e : all.entrySet()) {
            if (fine.contains(e.getKey())) continue;
            java.util.Properties m = new java.util.Properties();
            m.setProperty("number", e.getValue()[0]);
            m.setProperty(e.getValue()[1], e.getValue()[2]);
            Floater.writeMeta(a, e.getKey(), m);
        }
    }

    void build() {
        addDialCodes();
        actions.put("", "No action");
        actions.put("down", "Scroll down");
        actions.put("up", "Scroll up");
        for (String entry : new String[]{"93 Page down","92 Page up","4 Back","3 Home","187 Recent apps",
                "66 Enter","19 Arrow up","20 Arrow down","21 Arrow left","22 Arrow right","62 Space",
                "85 Play or pause","87 Next track","88 Previous track","24 Volume up","25 Volume down"}) {
            String[] pair = entry.split(" ", 2);
            actions.put("key:" + pair[0], pair[1]);
        }
        LinearLayout card = a.panel();
        card.addView(a.label("Crown and buttons", 20, TEXT, true));
        card.addView(a.caption("Test first. Turn the crown both ways, then click it once. Watch controls stay active. Events can arrive late or together."), a.below(6));
        card.addView(state = a.label("", 15, GREEN, true), a.below(16));
        card.addView(recent = a.caption(""), a.below(4));
        LinearLayout controls = a.line();
        controls.addView(test = a.button("Test keys", SURFACE, TEXT), a.weight(0));
        controls.addView(run = a.button("Run", GREEN, INK), a.weight(8));
        card.addView(controls, a.below(14));
        card.addView(stop = a.button("Stop", RED, INK), a.below(0));
        test.setOnClickListener(v -> start(false));
        run.setOnClickListener(v -> start(true));
        stop.setOnClickListener(v -> { if (WatchKeys.active != null) WatchKeys.active.finish("Stopped"); });
        a.keys.addView(card);
        a.keys.addView(a.caption("Test runs for 2 minutes without actions. Run keeps listening until you stop it, or dial 9 on the watch to turn shortcuts on or off. Actions work while the phone is awake and unlocked. Stop from here or the notification. Reading watch diagnostics uses extra battery."), a.below(12));
        a.keys.addView(miles = a.button("Connect Miles", SURFACE, TEXT), a.below(16));
        a.keys.addView(a.caption("Miles holds the watch: for its keys, faces and replies, and for dial code 11. Miles asks what to allow."), a.below(5));
        miles.setOnClickListener(v -> {
            if (MilesApi.isAvailable(a)) MilesApi.connect(a, 11, MilesApi.READ, MilesApi.WRITE, MilesApi.CONTROL);
            else Toast.makeText(a, "Install the newest Miles first", Toast.LENGTH_SHORT).show();
        });
        TextView typing = a.button("", SURFACE, TEXT);
        Runnable show = () -> typing.setText(KeypadLink.on(a) ? "Type by dialling: ON" : "Type by dialling: OFF");
        show.run();
        typing.setOnClickListener(v -> { KeypadLink.on(a, !KeypadLink.on(a)); show.run(); });
        a.keys.addView(typing, a.below(16));
        a.keys.addView(a.caption("Experimental. When a text box is open, dial the word on the watch. OFF brings the crown's letters back. Counts from the next time you start a mode."), a.below(5));
        TextView water = a.button("", SURFACE, TEXT);
        Runnable drops = () -> water.setText(WaterAlarm.on(a) ? "Water reminders: ON" : "Water reminders: OFF");
        drops.run();
        water.setOnClickListener(v -> { WaterAlarm.on(a, !WaterAlarm.on(a)); drops.run(); });
        a.keys.addView(water, a.below(16));
        a.keys.addView(a.caption("Every 2 hours from 8 am to 10 pm on the watch. Turn the crown for the glasses, hold it to save them in Miles."), a.below(5));
        TextView speaker = a.button("", SURFACE, TEXT);
        Runnable says = () -> speaker.setText(SpeakerAsk.on(a) ? "Ask before the speaker: ON" : "Ask before the speaker: OFF");
        says.run();
        speaker.setOnClickListener(v -> { SpeakerAsk.on(a, !SpeakerAsk.on(a)); says.run(); });
        a.keys.addView(speaker, a.below(16));
        a.keys.addView(a.caption("Spotify pauses and asks when it starts without headphones. A pause up to 2 minutes does not ask again."), a.below(5));
        a.keys.addView(a.label("Mappings", 18, TEXT, true), a.below(22));
        a.keys.addView(a.caption("Tap a row to assign an action. New button codes appear during testing. Avoid sensitive actions."), a.below(5));
        a.keys.addView(rows = a.column(), a.below(4));
        for (int code : new int[]{30, 31, 0x04000001}) add(code);
        for (String k : prefs().getAll().keySet()) add(Integer.parseInt(k));
    }

    private SharedPreferences prefs() { return a.getSharedPreferences("watchKeys", 0); }
    private void start(boolean enabled) {
        if (WatchKeys.active != null) return;
        if (enabled && prefs().getAll().isEmpty()) {
            Toast.makeText(a, "Choose a mapping first", Toast.LENGTH_SHORT).show();
            return;
        }
        a.startForegroundService(new Intent(a, WatchKeys.class).setAction(enabled ? "run" : "test"));
    }

    private void add(int code) {
        if (buttons.containsKey(code)) return;
        TextView b = a.button("", CARD, TEXT);
        b.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
        b.setPadding(a.dp(16), a.dp(14), a.dp(16), a.dp(14));
        b.setOnClickListener(v -> choose(code));
        buttons.put(code, b);
        rows.addView(b, a.below(10));
    }

    static String name(int code) {
        switch (code) {
            case 30: return "Clockwise";
            case 31: return "Counterclockwise";
            case Crown.CLICK: return "Crown click";
            case Crown.PRESS: return "Crown press";
            case Crown.LONG: case Crown.HOLD: case Crown.HOLD_6S: return "Crown hold";
            case Crown.LONG_RELEASE: return "Crown hold released";
            default: return String.format(Locale.ROOT, "Key 0x%08X", code);
        }
    }

    /** Whether Miles lets us in. Asks Miles, so not on the main thread. */
    private void checkMiles() {
        new Thread(() -> {
            boolean ok;
            try { ok = MilesApi.access(a).containsAll(Arrays.asList(MilesApi.READ, MilesApi.WRITE, MilesApi.CONTROL)); }
            catch (MilesApi.MilesException e) { ok = false; }
            boolean in = ok;
            a.ui.post(() -> miles.setText(in ? "Miles connected" : "Connect Miles"));
        }, "miles").start();
    }

    void resumed() { checkMiles(); refresh(); }

    void refresh() {
        boolean open = WatchKeys.active != null;
        state.setText(WatchKeys.status);
        recent.setText(WatchKeys.last);
        stop.setVisibility(open ? View.VISIBLE : View.GONE);
        ((View)test.getParent()).setVisibility(open ? View.GONE : View.VISIBLE);
        for (int key : WatchKeys.seen) add(key);
        buttons.forEach((code, b) -> {
            b.setEnabled(!open);
            String id = prefs().getString(code.toString(), "");
            String label = actions.get(id);
            if (id.startsWith("macro:")) label = "Play " + id.substring(6);
            if (id.startsWith("app:")) label = id.substring(id.indexOf('|') + 1);
            if (label == null && id.startsWith("key:")) label = KeyEvent.keyCodeToString(Integer.parseInt(id.substring(4)));
            b.setText(name(code) + "\n" + label);
        });
    }

    void save(int code, String id) {
        prefs().edit().putString(Integer.toString(code), id.isEmpty() ? null : id).apply();
        refresh();
    }

    private void choose(int code) {
        ArrayList<String> labels = new ArrayList<>(actions.values());
        labels.add(1, "Play a saved macro…");
        labels.add(2, "Open an app…");
        labels.add(3, "Other Android key…");
        new AlertDialog.Builder(a).setTitle(name(code)).setItems(labels.toArray(new String[0]), (d, i) -> {
            if (i == 1) {
                String[] files = a.dir().list((dir, f) -> f.matches("[A-Za-z0-9_-]+[.]mac"));
                if (files == null || files.length == 0) {
                    Toast.makeText(a, "Record a macro first", Toast.LENGTH_SHORT).show();
                    return;
                }
                Arrays.sort(files);
                for (int j=0; j<files.length; j++) files[j] = files[j].substring(0, files[j].length()-4);
                new AlertDialog.Builder(a).setTitle("Play macro").setItems(files,
                        (dialog, j) -> save(code, "macro:" + files[j])).show();
            } else if (i == 2) {
                List<ResolveInfo> apps = a.getPackageManager().queryIntentActivities(
                        new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
                apps.sort(new ResolveInfo.DisplayNameComparator(a.getPackageManager()));
                String[] names = new String[apps.size()];
                for (int j=0; j<names.length; j++) names[j] = apps.get(j).loadLabel(a.getPackageManager()).toString();
                new AlertDialog.Builder(a).setTitle("Open app").setItems(names, (dialog,j) -> {
                    android.content.pm.ActivityInfo info = apps.get(j).activityInfo;
                    save(code, "app:" + new ComponentName(info.packageName, info.name).flattenToString() + "|" + names[j]);
                }).show();
            } else if (i == 3) {
                List<String> keys = new ArrayList<>();
                List<Integer> ids = new ArrayList<>();
                for (int k = 1; k <= KeyEvent.getMaxKeyCode(); k++) {
                    String key = KeyEvent.keyCodeToString(k);
                    if (key.startsWith("KEYCODE_")) { keys.add(key.substring(8)); ids.add(k); }
                }
                new AlertDialog.Builder(a).setTitle("Android key").setItems(keys.toArray(new String[0]),
                        (dialog, j) -> save(code, "key:" + ids.get(j))).show();
            } else save(code, new ArrayList<>(actions.keySet()).get(i == 0 ? 0 : i - 3));
        }).show();
    }
}
