# Cool mode: dim and slow while the screen has its fault

At times this LCD shows a faint shadow of earlier pictures and touch gets slightly worse (main README, "Touch lag when the phone is hot"). Nothing reports the
shadow, but one chip drives touch and display, and it also sends **fault taps**: trains of interrupts 7 to 9 ms apart without a finger position
(`FTS_TS ... no touch point information`, or `abnormal touch data`, in the kernel log). The user asked to switch on those, not on the battery's
temperature: the screen gets hot, not the battery.

| | Fault taps |
|---|---|
| **On** | 12 in 2 minutes |
| **Off** | 4 or fewer in 3 minutes, after at least 3 minutes |
| **Never** | from 18 h to 10 h |

On: brightness 26 of 255 (10%), automatic brightness off, CPU at most 1.25 / 1.27 GHz instead of 1.80 / 2.32, and a notification for as long as it is on. Off: everything as before,
and adaptive brightness on, also if it was off (the user's wish). Brightness that the user changes meanwhile stays and is not put back. A lower CPU limit of
thermal-engine is not lifted while it is on. `/data/cool-mode/state` exists while it is on, so a restart in between goes on or puts everything back.

**Off by hand** (asked for by the user, 2 Jan 2027): the notification has "Off for an hour" and "Off for today", for when the screen is seen to be fine. It is Tap Macros'
(8.8, `CoolNote`): the script starts it with a broadcast; a button writes the end time to `/data/cool-mode/pause` and wakes the script (`USR1`, its number is in `pid`), so
everything is back at once. The log says `by-hand`: each one is a case where the fault taps were wrong, good for finding better limits.

**Not proven:** 1 Jan 2027, 21 fault taps around 15:12 when the user reported the fault, but also 30 around 15:45, when they said that it was fine.
`/data/cool-mode/log` (time, event, fault taps, battery in 0.1 °C; no positions) is for finding better limits: compare it with what the user reports.

**Only from 10 to 18 h** (the user, 1 Jan 2027: "this never happens at night, it's probably around noon"): at 21:52 it came on at 27 fault taps with the battery at
35 °C while the screen was fine, and only made the phone slow. So fault taps alone do not prove the fault. At 18 h it goes off by itself.

First time on its own: 1 Jan 2027, 18:21 to 18:25, 14 fault taps, battery only 37.1 °C. The user says that no phone was around then: the fault taps came without anybody touching it, and whether the shadow showed is not known.

- Test without a phone: `bash test.sh`.
- **Trial, not in the boot files yet:** runs until the next restart. Start as root: `setsid nohup sh /data/cool-mode/cool-mode.sh </dev/null >/dev/null 2>&1 &`.
  To keep it, add it to `odmfix` like `thermal-bridge` (back up first) once the user has said that it helps.
- Off at once: `setprop persist.coolmode.off 1`; on again: `setprop persist.coolmode.off 0`.
- Stop it by its process id: `pkill -f` with the path also hits the shell that runs it.
