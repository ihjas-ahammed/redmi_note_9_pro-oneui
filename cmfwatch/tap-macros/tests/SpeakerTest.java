package dev.local.macros;

public class SpeakerTest {
    private static void is(boolean got, boolean want, String what) { if (got != want) throw new AssertionError(what); }

    public static void main(String[] a) {
        SpeakerCheck s = new SpeakerCheck();
        is(s.playing(true, 1000), true, "first play aloud asks");
        is(s.playing(true, 1100), false, "asked once while it still plays");
        s.stopped(1200);
        is(s.playing(true, 2000), true, "play again without an answer asks again");
        s.stopped(2100);
        s.allow(3000);
        is(s.playing(true, 3100), false, "after yes it plays");
        is(s.playing(true, 900000), false, "a long song goes on");
        s.stopped(900000);
        is(s.playing(true, 900000 + SpeakerCheck.SAME), false, "short pause");
        s.stopped(2000000);
        is(s.playing(true, 2000001 + SpeakerCheck.SAME), true, "long pause asks");
        s.stopped(3000000);
        is(s.playing(false, 3000100), false, "headphones never ask");
        s.stopped(3000200);
        is(s.playing(true, 3000300), true, "headphones gone, then play: asks");
        System.out.println("Speaker tests passed");
    }
}
