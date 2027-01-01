package dev.local.hotspot;

import ai.meta.miles.api.MilesApi;
import android.content.Context;
import org.json.JSONObject;

/** The quick replies on the watch, which Miles keeps. Not on the main thread. */
final class Replies {
    /** Next set of ten; phrase (or null) goes on top of it. The answer starts with "Quick replies: set" when it worked. */
    static String next(Context c, String phrase) {
        try {
            MilesApi.watch(c, "reply_first", null, "text", phrase == null ? "" : phrase);
            JSONObject r = MilesApi.watch(c, "reply_set", null, "set", "next");
            return "Quick replies: set " + r.getInt("set") + " of " + r.getInt("sets") + (phrase == null ? "" : " + your phrase");
        } catch (Exception e) { return "Quick replies: " + e.getMessage(); }
    }
}
