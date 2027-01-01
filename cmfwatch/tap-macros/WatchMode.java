package dev.local.macros;

/** What the crown does while a special watch mode is on. The normal shortcuts are paused meanwhile. */
interface WatchMode {
    /** Their names, also the flag in the macro entry that holds the dial code: 66, 33, 44, 661, 11 and 664 (letter has none). */
    java.util.List<String> ALL = java.util.List.of("cursor", "reply", "books", "letter", "spotify", "miles", "water");

    /** The keys of the watch arrive from now on. Can come more than once. */
    default void ready() {}
    void turn(int steps);
    /** Which click of a quick series this is: 1, then 2 and 3 for a double and triple click. */
    void click(int count);
    /** The last double click turned out to be the start of a hold: take it back if possible. */
    default void notDouble() {}
    /** A text box is open, so a number dialled on the watch is text for it. May be asked from any thread. */
    default boolean typing() { return false; }
    /** Text is being typed: not in a box left open after sending. */
    default boolean writing() { return typing(); }
    /** A dial of 1 alone is for this mode now, and comes to dial(). May be asked from any thread. */
    default boolean one() { return false; }
    default void dial(String digits) {}
    /** Crown held. True when that should end the mode. */
    boolean hold();
    /** The power button was pressed: end without touching what is on the screen. Called before close. */
    default void taken() {}
    /** again: it was held off, and holding once more within a few seconds brings it back. */
    void close(boolean again);
}
