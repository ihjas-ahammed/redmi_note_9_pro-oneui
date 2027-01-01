#!/usr/bin/env bash
# Simulates warming up, cooling down, the user's own brightness, a restart and bad readings. Needs no phone.
set -u; cd "$(dirname "$0")"; w=$(mktemp -d); p=; trap 'kill -9 $p 2>/dev/null; rm -rf "$w"' EXIT; bad=0
for c in "0 1804800" "6 2323200"; do d=$w/cpu/cpu${c% *}/cpufreq; mkdir -p $d; echo ${c#* } | tee $d/cpuinfo_max_freq > $d/scaling_max_freq; done
cat > $w/set <<'X'
#!/bin/sh
d=$(dirname "$0"); [ $1 = get ] && cat $d/$3 || echo $4 > $d/$3
X
printf '#!/bin/sh\necho "$1" >> %s/notes\n' $w > $w/note; printf '#!/bin/sh\ncat %s/off\n' $w > $w/off.sh; chmod +x $w/set $w/note $w/off.sh
echo 0 > $w/off; echo 102 > $w/screen_brightness; echo 1 > $w/screen_brightness_mode; echo 365 > $w/t
run() { DIR=$w/state TEMP=$w/t CPU=$w/cpu SET=$w/set NOTE=$w/note OFFPROP=$w/off.sh EVERY=0.05 sh cool-mode.sh 2>/dev/null & p=$!; sleep 0.3; }
is() { got="$(cat $w/screen_brightness) $(cat $w/screen_brightness_mode) $(cat $w/cpu/cpu0/cpufreq/scaling_max_freq) $(cat $w/cpu/cpu6/cpufreq/scaling_max_freq)"
  [ "$got" = "$2" ] && echo "ok   $1" || { echo "FAIL $1: $got, not $2"; bad=1; }; }
t() { echo $1 > $w/t; sleep 0.4; }
N="102 1 1804800 2323200" C="26 0 1248000 1267200"
run;      is "normal" "$N"
t 384;    is "warm, not enough" "$N"
t 390;    is "fault: dim and slow" "$C"
t 375;    is "stays on while cooling" "$C"
echo 2323200 > $w/cpu/cpu6/cpufreq/scaling_max_freq; sleep 0.3; is "limit is set again" "$C"
echo 1113600 > $w/cpu/cpu6/cpufreq/scaling_max_freq; sleep 0.3; is "a lower limit stays" "26 0 1248000 1113600"
t 370;    is "back to normal" "$N"
t 395; echo 180 > $w/screen_brightness; sleep 0.3; is "the user's brightness stays" "180 0 1248000 1267200"
t 360;    is "and is not put back, but adaptive" "180 1 1804800 2323200"
echo 102 > $w/screen_brightness; echo 1 > $w/screen_brightness_mode
t 390; kill -9 $p; wait $p 2>/dev/null; t 360; run; is "restart while on puts it back" "$N"
t 390; echo 90 > $w/screen_brightness; kill -9 $p; wait $p 2>/dev/null; echo 2323200 > $w/cpu/cpu6/cpufreq/scaling_max_freq; run; is "restart while still warm goes on, not dimmed again" "90 0 1248000 1267200"
t 360;    is "cool: adaptive" "90 1 1804800 2323200"; echo 102 > $w/screen_brightness
echo 0 > $w/screen_brightness_mode; t 390; t 360; is "adaptive even if it was off before" "$N"
t 390; echo 1 > $w/off; sleep 0.4; is "switched off" "$N"; echo 0 > $w/off
t 390; t junk; is "a bad reading changes nothing" "$C"; t 1200; is "nor a wild one" "$C"
kill $p; sleep 0.4; is "stopped: back to normal" "$N"
echo 360 > $w/t; echo 20 > $w/screen_brightness; run; t 390; is "already darker: left" "20 1 1248000 1267200"; t 360; is "and after" "20 1 1804800 2323200"
exit $bad
