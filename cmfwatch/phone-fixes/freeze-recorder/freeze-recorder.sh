#!/system/bin/sh
# When the power key is held for 1.5 s, save what the display, GPU, touch and storage are doing. A forced restart follows
# about 8 s into the hold, so the most useful data is written and synced first. Sleeps in a blocking read otherwise.
# Files stay on the phone in /data/local/freeze (root only, newest 5). They contain logs: treat as private.
# usage: freeze-recorder.sh [snap]     Disable: setprop persist.freezerec.off 1
OUT=${OUT:-/data/local/freeze}
snap() {
  umask 077; d=$OUT/$(date +%Y%m%d-%H%M%S); mkdir -p $d || return
  I='fts|kgsl|sde|mdss|dsi|ufs'
  # First wave: plain kernel reads, done and synced in about a second even if Android is stuck.
  grep -E "$I" /proc/interrupts > $d/irq-a.txt
  { date; grep . /proc/uptime /proc/loadavg /proc/pressure/*; head -5 /proc/meminfo; } > $d/1-state.txt 2>&1 &
  dmesg 2>&1 | tail -n 600 > $d/3-dmesg.txt &
  sf=$(pidof surfaceflinger); hwc=$(pidof vendor.qti.hardware.display.composer-service); ss=$(pidof system_server)
  ps -AT -o PID,TID,S,WCHAN:28,CMD > $d/2-threads.txt 2>&1
  f=; for t in $(awk -v a="$sf" -v b="$hwc" '$3=="D"||$1==a||$1==b||$5~/^(crtc_|pp_event|kgsl|irq\/.*fts)/{print $2}' $d/2-threads.txt); do f="$f /proc/$t/stack"; done
  grep -v ffffffffffffffff $f > $d/2-stacks.txt 2>&1
  wait; grep -E "$I" /proc/interrupts > $d/irq-b.txt; sync; echo first > $d/done
  # Second wave: ask Android itself, each part limited so one hung service cannot block the rest.
  timeout 2 debuggerd -b $sf > $d/4-surfaceflinger.txt 2>&1 &
  timeout 2 debuggerd -b $hwc > $d/4-composer.txt 2>&1 &
  timeout 2 logcat -d -t 800 -v threadtime > $d/5-logcat.txt 2>&1 &
  timeout 3 dumpsys -t 2 SurfaceFlinger > $d/6-sf.txt 2>&1 &
  timeout 3 dumpsys -t 2 input > $d/6-input.txt 2>&1 &
  timeout 3 dumpsys -t 2 window displays > $d/6-window.txt 2>&1 &
  timeout 3 debuggerd -b $ss > $d/7-system_server.txt 2>&1 &
  wait; echo complete > $d/done; sync
  ls -d $OUT/2* | sort -r | tail -n +6 | while read -r o; do rm -rf "$o"; done
}
[ "$1" = snap ] && { snap; exit; }
[ "$(getprop persist.freezerec.off)" = 1 ] && exit 0
for e in /sys/class/input/event*; do read -r n < $e/device/name; [ "$n" = qpnp_pon ] && DEV=/dev/input/${e##*/}; done
[ -c "$DEV" ] || { log -t freeze-recorder "no power key device"; exit 1; }
while getevent -lqc 1 $DEV >/dev/null; do
  sleep 1.5
  getevent -lp $DEV | grep -q 'KEY_POWER\*' || continue
  log -t freeze-recorder "power key held, saving state"; snap
  while getevent -lp $DEV | grep -q 'KEY_POWER\*'; do sleep 1; done
done
