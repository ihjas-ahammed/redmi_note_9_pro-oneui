package dev.local.macros;

/** Which failed tries count as a wrong password. */
public class UnlockTest {
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] a) {
        check(UnlockService.failures("    numFailures=0\n    numDuplicateWrongGuesses=0\n") == 0, "none");
        check(UnlockService.failures("    numFailures=2\n    numDuplicateWrongGuesses=1\n") == 3, "repeated guesses count too");
        check(UnlockService.failures("nothing") == -1, "unknown");
        check(!UnlockService.wrong(0, 0), "typing that never arrived is not a wrong password");
        check(UnlockService.wrong(0, 1) && UnlockService.wrong(-1, 0) && UnlockService.wrong(0, -1), "wrong, or cannot tell");
        System.out.println("Unlock tests passed");
    }
}
