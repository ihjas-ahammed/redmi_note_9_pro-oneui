# Cool mode: dim and slow while the screen fault is likely

When the phone is warm, this LCD shows a faint shadow of earlier pictures and touch gets slightly worse (see the main README, "Touch lag when the phone is hot").
Nothing on the phone reports the shadow. The touch chip's empty frames are no sign either: 34 came within minutes while all was well. So the battery temperature decides:

| | Battery |
|---|---|
| Fault seen (1 Jan 2027, 15:10) | 39.0 to 39.7 °C |
| Fine again (15:50) | 37.0 °C |
| **On** | 38.5 °C, two readings 30 s apart |
| **Off** | 37.0 °C, two readings |

On: brightness 26 of 255 (10%), automatic brightness off, CPU at most 1.25 / 1.27 GHz instead of 1.80 / 2.32, and a notification. Off: everything as before, and adaptive brightness on, also if it was off (the user's wish).
Brightness that the user changes meanwhile stays and is not put back. A lower CPU limit of thermal-engine is never lifted while it is on. The state is in
`/data/cool-mode/state`, so a restart in between goes on if the phone is still warm, or puts everything back. It also comes on when charging or a game warms the battery that much.

- Test without a phone: `bash test.sh`. Checked on the phone with low thresholds: brightness 102, 26, 102; CPU down and back.
- **Trial, not in the boot files yet:** runs from `/data/cool-mode/cool-mode.sh` until the next restart. Start: `setsid nohup sh /data/cool-mode/cool-mode.sh </dev/null >/dev/null 2>&1 &` as root.
  To keep it, add it to `odmfix` like `thermal-bridge` (back up first) once the user has said that it helps.
- Off at once: `setprop persist.coolmode.off 1`; on again: `setprop persist.coolmode.off 0`.
- The two temperatures come from a single occurrence: adjust `ON` and `OFF` when the user reports the fault at another one.
