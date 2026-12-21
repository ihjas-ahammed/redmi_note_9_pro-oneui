package dev.local.macros;

final class KeyCommand {
    static String build(String action, int x, int y) {
        if ("down".equals(action) || "up".equals(action))
            return "cmd input mouse scroll " + x + " " + y + " --axis VSCROLL," + ("down".equals(action) ? -1 : 1);
        if (action.matches("key:[1-9][0-9]{0,2}")) return "cmd input keyevent " + action.substring(4);
        if (action.startsWith("app:") && action.indexOf('|') > 4) {
            String component = action.substring(4, action.indexOf('|'));
            if (component.matches("[A-Za-z0-9_.]+/[A-Za-z0-9_.$]+"))
                return "am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n '" + component + "'";
        }
        return null;
    }
}
