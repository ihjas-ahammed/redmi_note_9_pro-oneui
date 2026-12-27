package dev.local.macros;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import android.util.Log;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

/**
 * Your Spotify playlists, the one opened last first. Spotify gives its library only to apps it knows, but keeps the links of
 * the lists you opened in a small file. The names come from Spotify's public page for a link and are kept here, as are lists
 * that have left the file. Private ones have no public name: those appear only if their name is known already.
 */
final class Playlists {
    static final class Item {
        final String uri, name;
        Item(String uri, String name) { this.uri = uri; this.name = name; }
    }
    private static final String FILE = "/data/data/com.spotify.music/files/datastore/list-last-visited-store.pb";
    private static final Pattern URI = Pattern.compile("spotify:playlist:[0-9A-Za-z]{22}");

    static SharedPreferences names(Context c) { return c.getSharedPreferences("playlists", Context.MODE_PRIVATE); }

    /** Not on the main thread. Looks up missing names, up to 6 seconds. */
    static List<Item> load(Context c) {
        List<String> order = new ArrayList<>();
        try { order = order(Base64.decode(AdbShell.run("base64 " + FILE + " 2>/dev/null"), Base64.DEFAULT)); }
        catch (Exception e) { Log.w("Playlists", e.toString()); }
        SharedPreferences p = names(c);
        long today = System.currentTimeMillis() / 86400000L;
        ExecutorService pool = Executors.newFixedThreadPool(6);
        for (String uri : order) if (!p.contains(uri) && p.getLong("none " + uri, 0) != today) pool.execute(() -> {
            try {
                String name = lookUp(uri);
                if (name == null) p.edit().putLong("none " + uri, today).apply(); else p.edit().putString(uri, name).apply();
            } catch (Exception e) { Log.w("Playlists", e.getClass().getSimpleName()); } // no internet: next time
        });
        pool.shutdown();
        try { pool.awaitTermination(6, TimeUnit.SECONDS); } catch (InterruptedException ignored) {}
        Set<String> all = new LinkedHashSet<>(order);
        for (String k : new TreeSet<>(p.getAll().keySet())) if (k.startsWith("spotify:")) all.add(k);
        List<Item> out = new ArrayList<>();
        for (String uri : all) { String n = p.getString(uri, null); if (n != null) out.add(new Item(uri, n)); }
        return out;
    }

    /** The links in the file by the time behind each: field 2 of an entry, holding the time as field 1. */
    static List<String> order(byte[] d) {
        String s = new String(d, StandardCharsets.ISO_8859_1);
        Map<String, Long> when = new HashMap<>();
        for (Matcher m = URI.matcher(s); m.find(); ) {
            int i = m.end();
            long t = 0;
            if (i + 3 < d.length && d[i] == 0x12 && d[i + 2] == 0x08) {
                i += 3;
                for (int shift = 0; i < d.length && shift < 63; shift += 7) { t |= (long) (d[i] & 127) << shift; if (d[i++] >= 0) break; }
            }
            when.merge(m.group(), t, Math::max);
        }
        List<String> out = new ArrayList<>(when.keySet());
        out.sort((a, b) -> when.get(a).equals(when.get(b)) ? a.compareTo(b) : Long.compare(when.get(b), when.get(a)));
        return out;
    }

    private static String lookUp(String uri) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL("https://open.spotify.com/oembed?url=" + uri).openConnection();
        h.setConnectTimeout(4000);
        h.setReadTimeout(4000);
        try {
            if (h.getResponseCode() == 404) return null;
            if (h.getResponseCode() != 200) throw new IOException("answer " + h.getResponseCode());
            String name = new org.json.JSONObject(new String(h.getInputStream().readAllBytes(), StandardCharsets.UTF_8)).optString("title", "").trim();
            return name.isEmpty() ? null : name;
        } finally { h.disconnect(); }
    }
}
