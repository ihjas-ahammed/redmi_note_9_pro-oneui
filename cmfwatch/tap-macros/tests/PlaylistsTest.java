package dev.local.macros;

import java.io.*;

/** Reading the links and times out of Spotify's small file. */
public class PlaylistsTest {
    private static void entry(ByteArrayOutputStream o, String id, long time) throws IOException {
        o.write(new byte[]{0x0a, 0x39, 0x0a, 0x27});
        o.write(("spotify:playlist:" + id).getBytes("ISO-8859-1"));
        o.write(new byte[]{0x12, 0x0e, 0x08});
        for (; time > 127; time >>>= 7) o.write((int) (time & 127 | 128));
        o.write((int) time);
    }
    public static void main(String[] a) throws Exception {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        entry(o, "AAAAAAAAAAAAAAAAAAAAAA", 1798300000000L);
        entry(o, "BBBBBBBBBBBBBBBBBBBBBB", 1798388000000L);
        entry(o, "CCCCCCCCCCCCCCCCCCCCCC", 1798388000001L);
        if (!Playlists.order(o.toByteArray()).toString().equals("[spotify:playlist:CCCCCCCCCCCCCCCCCCCCCC, spotify:playlist:BBBBBBBBBBBBBBBBBBBBBB, spotify:playlist:AAAAAAAAAAAAAAAAAAAAAA]"))
            throw new AssertionError("order");
        if (!Playlists.order(new byte[0]).isEmpty()) throw new AssertionError("empty");
        if (!PlaylistOpener.button("Play playlist", "null") || !PlaylistOpener.button("Shuffle play playlist", "null") || !PlaylistOpener.button("Pause playlist", "null") || PlaylistOpener.button("Pause", "com.spotify.music:id/play_pause_button")
                || PlaylistOpener.button("Download playlist: Example", "") || PlaylistOpener.button("Playlists, show only playlists.", "")) throw new AssertionError("button");
        System.out.println("Playlist tests passed");
    }
}
