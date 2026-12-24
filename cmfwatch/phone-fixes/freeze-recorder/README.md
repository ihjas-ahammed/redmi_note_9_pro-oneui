# Screen freeze recorder

The user reports two freezes ending in a forced restart. For 23 Dec 2026, about 20:28, we know: a video app was on screen, the
system log was still running, the short power press was handled ("Screen Off", then "display ON -> OFF"), and the PMIC logged a
long power-key hold. The matching "OFF took N ms" line is missing, but 38% of such lines in that corrupted log are, so a stuck
display is likely and not proven. The date of the other freeze is unknown. The ramoops console size is 0, so no kernel log survives.

`freeze-recorder.sh` waits for a 1.5 s power-key hold and saves to `/data/local/freeze` (root only, newest 5):
`2-stacks.txt` (where display, GPU and touch threads are blocked), `3-dmesg.txt`, `irq-a/b.txt` (does the touch counter still move?),
then SurfaceFlinger, composer, input, window and system_server state. First data is synced 2.2 s after key down, everything
by 3.7 s. A forced restart needs about 8 s. A normal long press also saves one snapshot, which is harmless.

`bash test-phone.sh` tests it with a fake key. Read after a freeze: `adb pull /data/local/freeze`. It contains private logs.
Installed on odmfix as `etc/freeze-recorder.sh` and `etc/init/freeze-recorder.rc`. Disable: `setprop persist.freezerec.off 1`, reboot.
