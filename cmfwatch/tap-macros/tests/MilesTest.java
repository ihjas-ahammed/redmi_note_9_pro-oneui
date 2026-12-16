package dev.local.macros;

import java.io.IOException;
import java.util.Properties;
import java.util.UUID;

public final class MilesTest {
    public static void main(String[] args) throws Exception {
        Properties m = new Properties();
        if (Miles.enabled(m) || Miles.voice(m)) throw new AssertionError();
        for (String invalid : new String[]{"", "123@s.whatsapp.net", "1@bot --es jid 2@bot", "1@bot\n"}) {
            m.setProperty(Miles.KEY, invalid);
            try { Miles.address(m); throw new AssertionError(); }
            catch (IOException expected) {}
        }
        m.setProperty(Miles.KEY, "123@bot");
        if (!Miles.enabled(m) || !"123@bot".equals(Miles.address(m))) throw new AssertionError();
        if (!Miles.voice(m)) throw new AssertionError("Voice clips are the default");
        if (!WatchScript.backgroundRecorder(m) || !WatchScript.launchCommand(false, -1, Miles.voice(m))
                .equals("am start-foreground-service --user 0 -n dev.local.macros/.MilesAudio"))
            throw new AssertionError("Voice notes must run without a window");
        for (int flags = 0; flags < 16; flags++) {
            boolean publish = Miles.canPublish((flags & 1) != 0, (flags & 2) != 0, (flags & 4) != 0,
                    (flags & 8) != 0 ? 700 : 699);
            if (publish != (flags == 13)) throw new AssertionError("Unsafe audio release " + flags);
        }
        m.setProperty(Miles.TEXT, "1");
        if (WatchScript.backgroundRecorder(m) || !WatchScript.launchCommand(false, -1, Miles.voice(m))
                .endsWith(".LinkStart")) throw new AssertionError("Keep optional typed dictation");
        if (Miles.voice(m)) throw new AssertionError("milestext=1 keeps typed dictation");
        m.remove(Miles.TEXT);
        for (String ok : new String[]{"macro-note-1.ogg", "a-b.m4a"})
            if (!ok.matches(AudioShare.NAME)) throw new AssertionError(ok);
        for (String bad : new String[]{"../x.ogg", "x.ogg/..", "x.mp3", "x.ogg\n", ".ogg", "a/b.ogg"})
            if (bad.matches(AudioShare.NAME)) throw new AssertionError("Unsafe clip name: " + bad);
        for (int flags=0; flags<16; flags++) {
            boolean allow = Miles.canSend((flags & 1)!=0, (flags & 2)!=0 ? "hello" : "",
                    (flags & 4)!=0 ? "hello" : "other", (flags & 8)!=0);
            if (allow != (flags==15)) throw new AssertionError("Unsafe release: " + flags);
        }
        for (String prefix : new String[]{"macro-note-", "macro-", ""}) {
            String token = prefix + UUID.randomUUID();
            if (!ProfileReset.flag(token).getName().equals(token)) throw new AssertionError();
        }
        System.out.println("Miles dictation tests passed");
    }
}
