#!/usr/bin/env bash
# Simulates fault taps, the user's own brightness, a dark screen, restarts and bad readings. Needs no phone.
set -u; cd "$(dirname "$0")"; w=$(mktemp -d); p=; trap 'kill -9 $p 2>/dev/null; rm -rf "$w"' EXIT; bad=0
for c in "0 1804800" "6 2323200"; do d=$w/cpu/cpu${c% *}/cpufreq; mkdir -p $d; echo ${c#* } | tee $d/cpuinfo_max_freq > $d/scaling_max_freq; done
cat > $w/set <<'X'
#!/bin/sh
d=$(dirname "$0"); [ $1 = get ] && cat $d/$3 || echo $4 > $d/$3
X
printf '#!/bin/sh\ncat %s/off\n' $w > $w/off.sh; printf '#!/bin/sh\ncat %s/n\n' $w > $w/count; printf '#!/bin/sh\ncat %s/h\n' $w > $w/hour; echo 12 > $w/h; printf '#!/bin/sh\necho $1 >> %s/said\n' $w > $w/say; chmod +x $w/say $w/set $w/off.sh $w/count $w/hour
echo 0 > $w/off; echo 102 > $w/screen_brightness; echo 1 > $w/screen_brightness_mode; echo 365 > $w/t; echo 600 > $w/lit; echo 0 > $w/n
run() { DIR=$w/state TEMP=$w/t LIT=$w/lit CPU=$w/cpu SET=$w/set COUNT=$w/count HOUR=$w/hour NOTE=$w/say OFFPROP=$w/off.sh EVERY=0.02 sh cool-mode.sh 2>$w/err & p=$!; sleep 0.3; }
is() { got="$(cat $w/screen_brightness) $(cat $w/screen_brightness_mode) $(cat $w/cpu/cpu0/cpufreq/scaling_max_freq) $(cat $w/cpu/cpu6/cpufreq/scaling_max_freq)"
  [ "$got" = "$2" ] && echo "ok   $1" || { echo "FAIL $1: $got, not $2"; bad=1; }; }
n() { echo $1 > $w/n; sleep 0.7; }
cap() { echo $1 > $w/cpu/cpu6/cpufreq/scaling_max_freq; sleep 0.2; }
N="102 1 1804800 2323200" C="26 0 1248000 1267200"
run;      is "normal" "$N"
n 11;     is "a few fault taps" "$N"
echo 0 > $w/lit; sleep 0.3; n 30; is "dark screen" "$N"; echo 600 > $w/lit
n 21;     is "fault: dim and slow" "$C"
n 5;      is "stays on while some still come" "$C"
cap 2323200; is "limit is set again" "$C"
cap 1113600; is "a lower limit stays" "26 0 1248000 1113600"
n 4;      is "back to normal" "$N"
echo 0 > $w/screen_brightness_mode; n 20; n 0; is "adaptive even if it was off before" "$N"
n 20; echo 180 > $w/screen_brightness; sleep 0.2; is "the user's brightness stays" "180 0 1248000 1267200"
kill -9 $p; wait $p 2>/dev/null; cap 2323200; run; is "restart goes on, not dimmed again" "180 0 1248000 1267200"
n 0;      is "not put back, but adaptive" "180 1 1804800 2323200"; echo 102 > $w/screen_brightness
n 20; kill -9 $p; wait $p 2>/dev/null; echo 0 > $w/n; run; sleep 0.5; is "restart when all is well puts it back" "$N"
n 20; echo 1 > $w/off; sleep 0.3; is "switched off" "$N"; echo 0 > $w/n; echo 0 > $w/off
for h in 22 03 09 18; do echo $h > $w/h; n 20; is "never at $h h" "$N"; done
echo 10 > $w/h; sleep 0.3; is "by day it does" "$C"; echo 18 > $w/h; sleep 0.3; is "on when the evening comes: off" "$N"; echo 17 > $w/h; echo 0 > $w/n; sleep 0.3
n 20; n junk; is "a bad count changes nothing" "$C"
kill $p; sleep 0.4; is "stopped: back to normal" "$N"
run; n 20; was=$(tail -n1 $w/said); echo $(($(date +%s)+3)) > $w/state/pause; kill -USR1 $p; sleep 0.3; is "turned off by hand" "$N"
[ "$was $(tail -n1 $w/said)" = "on off" ] && grep -q " by-hand 20 " $w/state/log && echo "ok   the notification comes and goes" || { echo "FAIL notification: $was, $(tail -n1 $w/said)"; bad=1; }
n 20; is "stays off for that time" "$N"; sleep 2.6; is "and can come again" "$C"; echo junk > $w/state/pause; n 20; is "a bad pause is none" "$C"; rm $w/state/pause
kill $p; sleep 0.4
echo junk > $w/n; run; is "a bad count does not start it" "$N"
echo 20 > $w/screen_brightness; n 20; is "already darker: left" "20 1 1248000 1267200"; n 0; is "and after" "20 1 1804800 2323200"
grep -q " on 20 365$" $w/state/log && ! grep -qE " (on|off) [0-9]{5}" $w/state/log && echo "ok   the log has the number of fault taps" || { echo "FAIL log"; bad=1; }
[ -s $w/err ] && { echo "FAIL errors:"; sort -u $w/err | head -5; bad=1; }
exit $bad
