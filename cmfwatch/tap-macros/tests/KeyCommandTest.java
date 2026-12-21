package dev.local.macros;

public class KeyCommandTest {
    static void check(String input, String expected) {
        if (!java.util.Objects.equals(expected, KeyCommand.build(input, 500, 800)))
            throw new AssertionError(input);
    }

    public static void main(String[] args) {
        check("up", "cmd input mouse scroll 500 800 --axis VSCROLL,1");
        check("down", "cmd input mouse scroll 500 800 --axis VSCROLL,-1");
        check("key:85", "cmd input keyevent 85");
        check("app:dev.example/dev.example.Start$Home|Label ' ; ignored",
                "am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n 'dev.example/dev.example.Start$Home'");
        for (String invalid : new String[]{"", "macro:demo", "key:", "key:1 2", "key:-1",
                "app:demo/main", "app:/|demo", "app:demo/main'|Label", "app:demo/main;echo|Label"}) check(invalid, null);
        System.out.println("Watch key command checks passed");
    }
}
