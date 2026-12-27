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
        String xml = "<shortcut id=\"911234500001@lid\" activity=\"x\" title=\"Physics &amp; Maths &#128512;\" titleid=\"0\"><shortcut id=\"120363000000000001@g.us\" title=\"Class 10\">"
                + "<shortcut id=\"911234500002@lid\" title=\"Class 10\"><shortcut id=\"open_camera\" title=\"Camera\">";
        if (!WhatsApp.addresses(xml, "Physics & Maths \uD83D\uDE00").equals(java.util.List.of("911234500001@lid"))) throw new AssertionError(WhatsApp.addresses(xml, "Physics & Maths \uD83D\uDE00"));
        if (WhatsApp.addresses(xml, "Class 10").size() != 2 || !WhatsApp.addresses(xml, "Class").isEmpty() || !WhatsApp.addresses(xml, "Camera").isEmpty()) throw new AssertionError("names must match whole");
        System.out.println("WhatsApp message tests passed");
    }
}
