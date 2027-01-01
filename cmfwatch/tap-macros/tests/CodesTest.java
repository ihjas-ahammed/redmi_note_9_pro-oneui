package dev.local.macros;

import java.util.*;

/** The watch's own dial codes: none twice, and the photo ones as Root.run reads them. */
public class CodesTest {
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }
    public static void main(String[] a) {
        Map<String,String> byCode = new HashMap<>();
        for (String[] c : KeyPanel.dialCodes().values()) {
            check(c[0].matches("[0-9]{1,8}") && byCode.put(c[0], c[1] + "=" + c[2]) == null, "twice: " + c[0]);
        }
        check(byCode.size() == 66, "count " + byCode.size());
        String[][] want = {{"77", "photo=0"}, {"771", "photo=0"}, {"772", "photo=1"}, {"779", "photo=8"}, {"770", "photo=clear"}, {"7715", "photo=0/5"}, {"7728", "photo=1/8"}, {"7792", "photo=8/2"}, {"66", "cursor=1"}, {"662", "cursor=whatsapp"}, {"6621", "cursor=search"}, {"663", "cursor=claude"}, {"661", "spotify=1"}, {"11", "miles=1"}, {"664", "water=1"}};
        for (String[] w : want) check(w[1].equals(byCode.get(w[0])), w[0]);
        check(!byCode.containsKey("7711") && !byCode.containsKey("7705"), "only 2, 4, 5, 6, 8");
        System.out.println("Code tests passed");
    }
}
