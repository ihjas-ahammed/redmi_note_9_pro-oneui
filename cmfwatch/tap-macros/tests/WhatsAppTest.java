package dev.local.macros;

public class WhatsAppTest {
    static void is(String a, String b) { if (!a.equals(b)) throw new AssertionError(a + " is not " + b); }
    public static void main(String[] a) {
        WhatsApp.Message m = new WhatsApp.Message();
        m.add("name_in_group_tv", "Someone", ""); m.add("quoted_text", "older", ""); m.add("message_text", "Are you coming", ""); m.add("date", "1:20 PM", "");
        is(m.label(), "Someone: Are you coming · 1:20 pm");
        m = new WhatsApp.Message(); m.add("message_text", "Yes", ""); m.add("date", "1:21 PM", ""); m.add("status", "", "Read");
        is(m.label(), "You: Yes · 1:21 pm");
        m = new WhatsApp.Message(); m.add("control_btn", "", "Play voice message"); m.add("duration", "0:12", ""); m.add("date", "2:00 PM", "");
        is(m.label(), "Play voice message, 0:12 · 2:00 pm");
        m = new WhatsApp.Message(); m.add("conversation_row_date_divider", "Today", ""); is(m.label(), "");
        if (!WhatsApp.isHint("Message") || !WhatsApp.isHint("Ask Meta AI or Search") || WhatsApp.isHint("Hello")) throw new AssertionError();
        java.util.List<String> l = java.util.Arrays.asList("Bookmark", "Pause recording", "Stop", "Save the date", "Don't stop");
        if (ScreenCursor.pick(l, ScreenCursor.PAUSE) != 1 || ScreenCursor.pick(l, ScreenCursor.END) != 2 || ScreenCursor.pick(l, ScreenCursor.RESUME) != -1) throw new AssertionError();
        System.out.println("WhatsApp message tests passed");
    }
}
