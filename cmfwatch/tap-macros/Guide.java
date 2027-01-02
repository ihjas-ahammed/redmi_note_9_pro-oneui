package dev.local.macros;

import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.*;
import java.util.*;

import static dev.local.macros.Main.*;

/** The Codes page: every number you can dial on the watch and what the crown does. Reads your own macros live. */
final class Guide {
    static final int AMBER = 0xFFF2C166, MODE = 0xFF8AB4F8;
    private final Main a;
    private LinearLayout page;

    Guide(Main activity) { a = activity; }

    void build(LinearLayout into) { page = into; refresh(); }

    void refresh() {
        page.removeAllViews();
        LinearLayout key = a.panel();
        key.addView(a.label("Watch codes", 20, TEXT, true));
        key.addView(a.caption("Dial a code on the watch. The call never goes through."), a.below(6));
        LinearLayout legend = a.line();
        legend.addView(dot("Quick", GREEN), a.weight(0));
        legend.addView(dot("Crown mode", MODE), a.weight(4));
        legend.addView(dot("Pauses music", AMBER), a.weight(4));
        key.addView(legend, a.below(12));
        page.addView(key);

        Map<String, String> codes = new TreeMap<>(Comparator.comparingInt(String::length).thenComparing(x -> x));
        String recorder = null, miles = null;
        boolean clips = false;
        String[] files = a.dir().list((d, f) -> f.endsWith(".meta"));
        if (files != null) for (String f : files) {
            String n = f.substring(0, f.length() - 5);
            Properties m = Floater.readMeta(a, n);
            String code = m.getProperty("number", "");
            if (code.isEmpty() || m.containsKey("keys") || m.containsKey("photo") || WatchMode.ALL.stream().anyMatch(m::containsKey)) continue;
            if (m.containsKey("watchplay")) clips = true;
            else if (m.containsKey(WatchScript.RECORDER)) recorder = code;
            else if (Miles.enabled(m)) miles = code;
            else {
                String app = m.getProperty("label", "");
                boolean call = "1".equals(m.getProperty("script")) || "1".equals(m.getProperty("watchaudio"));
                codes.put(code, (call ? "!" : "") + n.replace('_', ' ') + (app.isEmpty() ? "" : "\nIn " + app));
            }
        }

        LinearLayout crown = card("Crown modes", null);
        row(crown, "9", MODE, "Shortcuts on or off", "The crown runs your own actions from the Keys tab.");
        row(crown, "66", MODE, "Scroll the screen", "Pick and press anything on the phone. In an open text box, the crown types. With no app open you get your apps, most used first. Turning it off goes to the home screen.");
        row(crown, "662", MODE, "WhatsApp", "66, starting at your chats. 6621 starts in the search.");
        row(crown, "663", MODE, "Claude", "Pick a session. Then read its latest output, see if it is running, write, or attach a file. Dial 1 to write; in the file list, 1 goes to sdcard.");
        row(crown, "33", MODE, "Answer notifications", "Works with the phone locked. No internet needed to type.");
        row(crown, "44", MODE, "Read a book", "Your latest books from Play Books, three lines at a time.");
        row(crown, "661", MODE, "Spotify", "Turn to pick a playlist, click plays it on your earbuds, or on the watch without them. Then turning is the volume, click pauses, 2 clicks go back to the lists. Hold exits, the music stays.");
        row(crown, "11", MODE, "Miles", "Your running task, routine, projects, goals and money. Works with the screen off. Connect it once in the Keys tab.");
        row(crown, "664", MODE, "Water", "Turn for the glasses, hold to save them in Miles, 2 clicks to leave. Comes by itself every 2 hours from 8 am to 10 pm, and again every 5 minutes, up to 5 times, until you answer; the switch is in the Keys tab.");
        LinearLayout photo = card("Photo on the watch", "Your gallery's pictures as watchface. They always use the same place.");
        row(photo, "77", MODE, "Newest picture", "It appears by itself after a few seconds.");
        row(photo, "771–779", MODE, "Pick one", "771 is the newest, 772 the one before it, and so on.");
        row(photo, "7715", MODE, "Zoom in", "One more digit is the place on the dial pad: 2 top, 4 left, 5 middle, 6 right, 8 bottom.");
        row(photo, "770", MODE, "Remove it", "Your other faces stay.");
        LinearLayout moves = card("Crown moves", null);
        move(moves, "Turn", "Next or previous item");
        move(moves, "Click", "Open it, or press it");
        move(moves, "2 clicks", "Quickly: the phone's Back button (66)");
        move(moves, "Hold", "Exit. In the app list, open the app");
        move(moves, "Dial", "The same code again always exits");
        move(moves, "Power", "Touch and auto-rotate are off while 66, 33 or 44 is on, and a screen that was off stays black. The phone's power button ends the mode and gives everything back");
        move(moves, "Hold again", "Within 5 s of holding it off: back on, no dialling");
        LinearLayout chats = card("WhatsApp in 66 and 662", "Only what you need is listed.");
        move(chats, "Chats", "Search first, then your recent chats");
        move(chats, "Search", "Type, then hold: the matching chats");
        move(chats, "In a chat", "Newest message. Turn back for older, on for the message box and voice message");
        move(chats, "Dial 1", "In the chats: search, however far down you are. In a chat: the message box. After a click on a message: Forward (click names, then Send), Share to an app such as Claude, Reply and so on");
        LinearLayout life = card("Miles in 11", "Turn picks, click does what the card says, 2 clicks or hold go back.");
        move(life, "Task", "Start it, then each click checks the current step and shows the next. Turn on for a new next step, finish and stop");
        move(life, "Goals", "Click checks one or counts +1. A time goal opens its task");
        move(life, "Finance", "Balance first, then spend, income and what is left today, this week and month");
        move(life, "Amount", "Click adds the digit, hold goes on. Then pick category and account, and click to log it");
        move(life, "Undo", "Back 1 from the first item: takes your last change back");
        LinearLayout book = card("Books in 44", "Play Books turns its page along with you, so your place is kept.");
        move(book, "Click", "In the list: read it. On a page: the next card");
        move(book, "Turn", "On a page: the next or last card, and over the page ends by itself");
        move(book, "Search", "The last item, one turn back from the first");
        move(book, "Hold", "On a page: back to the list. In the list: exit");
        LinearLayout rec = card("Recording in 66", "Pick Voice message in a WhatsApp chat, or start a recording in any app. No call is made.");
        move(rec, "Assistant", "Sound and mic go to your earbuds when they are in. Without them, in 66 and 661 it opens the watch's speaker and microphone. When something wants to play or record, it is paused and you are asked to press it. The crown and cards rest until then. Press again to close it. Music goes on there after the mode; without earbuds it pauses when the link closes");
        move(rec, "Click", "Mute or go on");
        move(rec, "Hold", "Send, or finish the recording. Before you have spoken it cancels");
        move(rec, "Turn", "In other apps: pick a button yourself, such as pause or stop, then click it. Offered when none is found");
        move(rec, "3 clicks", "Throw the voice message away");
        LinearLayout dial = card("Dial keyboard", "New, being tried. With a text box open in 66, 662, 663, 33, 44 or 11, or an amount in 11, the watch shows the keypad face. Open its dial pad, enter a word as on an old phone and press call. Nothing is called. Your own face comes back when the text is sent. Switch it off in the Keys tab.");
        move(dial, "2 – 9", "Letters: 2 a, 22 b, 222 c. Hello is 44 33 555 555 666");
        move(dial, "Turn", "Right after a word: another word with the same presses, such as on for no. One turn back is the number itself");
        move(dial, "0", "Space, and the only thing that makes one: 0 before the next word. Without it the letters join, so a word can be dialled in parts");
        move(dial, "1", "Full stop. 11 comma, 111 ?, 1111 !, 11111 '");
        move(dial, "*", "Deletes one letter, ** two");
        move(dial, "#", "Sends. Also right after a word: 66655#. Two of them never send");
        move(dial, "Numbers", "Put ## first: ##123 types 123, ##123# sends it too. Another ## goes back to letters. In a box for numbers only, and for amounts in 11, digits go in as they are: 250, or 12#50 for 12.50. Never dial 100, 101, 102, 108 or 112 alone: those are real emergency calls");
        move(dial, "Crown", "Hold sends, 2 clicks delete a letter, 3 cancel. A single click does nothing");
        move(dial, "Codes", "While a text box is open, 66 and the other codes are letters. Close the box first");
        LinearLayout type = card("Crown keyboard", "When the dial keyboard is off. Used by 33, by the search in 44 and by text boxes in 66. Letters come likeliest first, learned from Gboard and from how you begin your replies. After them come numbers, then symbols.");
        move(type, "Turn", "Change the letter in [ ]");
        move(type, "Click", "Add it");
        move(type, "2 clicks", "Quickly: delete the last letter, or go back if there is none");
        move(type, "3 clicks", "Quickly: cancel, nothing is sent");
        move(type, "Back 1", "Space");
        move(type, "Back 2", "Delete");
        move(type, "Back 3", "Send");
        move(type, "Back 4", "Leave, keeping the text in 66");
        move(type, "Hold", "Send. Hold again to exit");
        EditText practice = a.field("", "Practise here: tap, then dial 66", false);
        type.addView(practice, a.below(14));

        LinearLayout phone = card("Phone switches", null);
        row(phone, "3", GREEN, "Hotspot", null);
        row(phone, "4", GREEN, "Mobile data", null);
        row(phone, "5", GREEN, "Wi-Fi", null);
        row(phone, "6", GREEN, "Watch mic mode", null);

        LinearLayout sound = card("Sound and talking", null);
        row(sound, "1", AMBER, "Music on the watch", null);
        row(sound, "8", AMBER, "Presenter", "The crown changes slides. Hang up to stop.");
        if (miles != null) row(sound, miles, AMBER, "Talk to Miles", "Speak, then hang up to send.");
        if (recorder != null) row(sound, recorder, AMBER, "Recorder", "Mute pauses, hang up saves.");
        if (clips) row(sound, "450–459", AMBER, "Play recordings", "450 is the newest.");

        LinearLayout quick = card("Quick replies", null);
        row(quick, "00", AMBER, "Next set of replies", null);
        row(quick, "00…", AMBER, "Type one word", "Keypad: 1 abcd · 2 efg · 3 hij · 4 klm · 5 nop · 6 qrs · 7 tuv · 8 wxy · 9 z. Press n times for the nth letter, 0 ends a letter.");
        row(quick, "000…", AMBER, "Saved phrase", "000, then the phrase's code from the Replies tab.");

        LinearLayout mine = card("Your macros", codes.isEmpty() ? "Give a macro a watch code and it shows up here." : null);
        codes.forEach((code, what) -> {
            boolean call = what.startsWith("!");
            String[] t = what.substring(call ? 1 : 0).split("\n", 2);
            row(mine, code, call ? AMBER : GREEN, t[0], t.length > 1 ? t[1] : null);
        });
    }

    private LinearLayout card(String title, String note) {
        LinearLayout p = a.panel();
        p.addView(a.label(title, 17, TEXT, true));
        if (note != null) p.addView(a.caption(note), a.below(6));
        page.addView(p, a.below(12));
        return p;
    }

    private TextView dot(String text, int color) {
        TextView v = a.label("●  " + text, 12, color, true);
        v.setMaxLines(1);
        return v;
    }

    private void row(LinearLayout into, String code, int color, String title, String note) {
        TextView chip = a.label(code, code.length() > 4 ? 13 : 17, INK, true);
        chip.setGravity(Gravity.CENTER);
        chip.setMaxLines(1);
        chip.setPadding(a.dp(6), a.dp(6), a.dp(6), a.dp(6));
        chip.setBackground(round(color, a.dp(12)));
        put(into, chip, title, note);
    }

    private void move(LinearLayout into, String name, String what) {
        TextView chip = a.label(name, 13, TEXT, true);
        chip.setGravity(Gravity.CENTER);
        chip.setMaxLines(1);
        chip.setPadding(a.dp(6), a.dp(6), a.dp(6), a.dp(6));
        chip.setBackground(round(SURFACE, a.dp(12)));
        put(into, chip, what, null);
    }

    private void put(LinearLayout into, TextView chip, String title, String note) {
        LinearLayout line = a.line();
        line.addView(chip, new LinearLayout.LayoutParams(a.dp(74), -2));
        LinearLayout words = a.column();
        words.addView(a.label(title, 15, TEXT, note != null || chip.getCurrentTextColor() == INK));
        if (note != null) words.addView(a.caption(note), a.below(2));
        LinearLayout.LayoutParams p = a.weight(14);
        line.addView(words, p);
        into.addView(line, a.below(12));
    }
}
