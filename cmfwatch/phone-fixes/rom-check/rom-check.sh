#!/usr/bin/env bash
# Read-only health check for any custom ROM over adb. Changes nothing on the phone. About 15 seconds.
# usage: rom-check.sh [adb-serial]     Root (adb root / userdebug) gives fuller results.
# It never reads /proc/vmallocinfo: on some 4.14 kernels that read leaks a lock until reboot.
set -u
A=(adb); [ $# -ge 1 ] && A=(adb -s "$1")
"${A[@]}" get-state >/dev/null 2>&1 || { echo "no device (adb connect IP:5555, or plug in USB)"; exit 1; }
timeout 90 "${A[@]}" shell sh <<'DEV'
T=$(mktemp -d /data/local/tmp/romcheck.XXXXXX) || exit 1
trap 'rm -rf "$T"' EXIT
flag() { echo "  [!] $*"; }
ok() { echo "  [ok] $*"; }
stuck() { ps -A -o PID,S,ELAPSED,WCHAN:24,ARGS 2>/dev/null | awk '$2=="D"'; }
restarting() { getprop | grep -E '^\[init\.svc\.[^]]*\]: \[restarting\]' | sed -E 's/^\[init\.svc\.([^]]*)\].*/\1/'; }
LP=$(pidof lmkd)
stuck > $T/d1; restarting > $T/r1
w1=$(awk '/^voluntary/{print $2}' /proc/$LP/status 2>/dev/null)
c1=$(awk '{print $14+$15}' /proc/$LP/stat 2>/dev/null)
( dumpsys -t 20 package dexopt > $T/dex 2>/dev/null ) &
( dumpsys -t 20 batterystats --charged 2>/dev/null | grep -E 'Time on battery|Kernel Wake lock' | head -8 > $T/bat ) &
( logcat -d -t 4000 -v threadtime > $T/log 2>/dev/null ) &
( dmesg > $T/dmesg 2>/dev/null ) &
( dumpsys -t 10 thermalservice > $T/therm 2>/dev/null ) &
sleep 10
w2=$(awk '/^voluntary/{print $2}' /proc/$LP/status 2>/dev/null)
c2=$(awk '{print $14+$15}' /proc/$LP/stat 2>/dev/null)
stuck > $T/d2; restarting > $T/r2
wait

echo "== ROM"
echo "  $(getprop ro.product.device) | $(getprop ro.build.display.id) | Android $(getprop ro.build.version.release) | $(uname -r)"
echo "  up $(awk '{printf "%.1f h",$1/3600}' /proc/uptime), SELinux $(getenforce 2>/dev/null), uid $(id -u)"

echo "== Memory pressure"
av=$(awk '/MemAvailable/{print int($2/1024)}' /proc/meminfo); tot=$(awk '/MemTotal/{print int($2/1024)}' /proc/meminfo)
p=$(awk '/^some/{sub("avg60=","",$3);print int($3)}' /proc/pressure/memory 2>/dev/null)
echo "  available $av of $tot MB, PSI memory some(60s)=${p:-unreadable}%"
if [ -n "$p" ] && [ "$p" -ge 40 ] && [ $((av*100/tot)) -ge 15 ]; then flag "PSI claims heavy pressure while memory is free: false PSI. Run kernel-lint.py on the kernel source."; else [ -n "$p" ] && ok "PSI is plausible"; fi
if [ -n "$w1" ] && [ -n "$w2" ]; then
  r=$(((w2-w1)/10)); echo "  lmkd: $r wakeups/s, $(( (c2-c1)/10 ))% of one core"
  [ $r -ge 20 ] && flag "lmkd should be almost idle when the phone is idle"
fi

echo "== Stuck kernel tasks (uninterruptible in both samples, 10 s apart)"
awk 'NR==FNR{a[$1]=1;next} ($1 in a)' $T/d1 $T/d2 > $T/d
if [ -s $T/d ]; then flag "stuck:"; sed 's/^/      /' $T/d; else ok "none"; fi

echo "== Sleep and wakelocks (since last charge)"
sed 's/^ */  /' $T/bat

echo "== Services restarting in a loop"
if [ -s $T/r1 ] || [ -s $T/r2 ]; then flag "$(sort -u $T/r1 $T/r2 | tr '\n' ' ')"; else ok "none seen"; fi
grep -oE "Could not find '[^']+' for ctl.interface_start" $T/dmesg | sort | uniq -c | sort -rn | head -4 | while read -r n rest; do [ "$n" -ge 20 ] && flag "missing HAL requested $n times: $rest"; done

echo "== Compiled code for running apps"
awk '/^ *\[[a-z][^ ]*\]$/{p=$1;gsub(/[][]/,"",p)} /status=/{s[p]=s[p] $0} END{for(k in s) if (s[k] !~ /status=(speed|everything)/) print k}' $T/dex > $T/v
ps -A -o RSS,NAME | awk 'NR>1{n=$2;sub(/:.*/,"",n);r[n]+=$1} END{for(k in r)print k,int(r[k]/1024)}' > $T/ps
awk 'NR==FNR{v[$1]=1;next} ($1 in v){print $2,$1}' $T/v $T/ps | sort -rn > $T/slow
echo "  $(wc -l < $T/slow) running packages have no native code. Largest:"; head -8 $T/slow | awk '{printf "      %s (%d MB)\n",$2,$1}'
echo "      compile one:  cmd package compile -m speed -f PACKAGE    undo:  cmd package compile --reset PACKAGE"

echo "== CPU, GPU, thermal"
for q in /sys/devices/system/cpu/cpufreq/policy*; do
  m=$(cat $q/scaling_max_freq); h=$(cat $q/cpuinfo_max_freq); echo "  $(basename $q) $(cat $q/scaling_governor) max $((m/1000)) of $((h/1000)) MHz"
  [ "$m" -lt "$h" ] && flag "$(basename $q) is capped below its hardware maximum"
done
g=/sys/class/kgsl/kgsl-3d0/devfreq; [ -r $g/governor ] && echo "  gpu $(cat $g/governor) max $(( $(cat $g/max_freq)/1000000 )) MHz"
grep -q 'HAL Ready: true' $T/therm && ok "thermal HAL connected" || flag "thermal HAL not connected: Android cannot see temperatures"

echo "== Noisiest log sources (last 4000 lines)"
awk '{t=$6; if(t==":")t="(no tag)"; print t}' $T/log | sort | uniq -c | sort -rn | head -5 | sed 's/^/  /'

echo "== Native crashes (newest)"
ls -t /data/tombstones 2>/dev/null | grep -v pb | head -4 | while read -r f; do echo "  $(stat -c %y /data/tombstones/$f | cut -c1-16) $(grep -m2 -E '^Cmdline|^Abort' /data/tombstones/$f | tr '\n' ' ' | cut -c1-150)"; done
DEV
