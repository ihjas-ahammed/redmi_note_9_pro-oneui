#!/system/bin/sh
# This vendor image has no thermal HAL, so Android never learns that the phone is hot. Feed it the board's skin sensor.
# Reports at most SEVERE: Android powers the phone off at SHUTDOWN, and real protection stays with the kernel and thermal-engine.
# Disable: setprop persist.thermalbridge.off 1
[ "$(getprop persist.thermalbridge.off 2>/dev/null)" = 1 ] && exit 0
SENSOR=${SENSOR:-} SEND=${SEND:-"timeout 5 cmd thermalservice inject-temperature SKIN"} EVERY=${EVERY:-30}
if [ -z "$SENSOR" ]; then
  for z in /sys/class/thermal/thermal_zone*; do
    read -r n < $z/type && [ "$n" = quiet-therm-usr ] && SENSOR=$z/temp && break
  done
fi
[ -r "$SENSOR" ] || { log -t thermal-bridge "no sensor"; exit 1; }
set -- NONE LIGHT MODERATE SEVERE
level=0 last=-99000 age=0
trap '$SEND NONE quiet-therm >/dev/null 2>&1; exit 0' TERM INT
while :; do
  t=; read -r t < $SENSOR
  case $t in ''|*[!0-9]*) t=0;; esac
  if [ $t -ge 5000 ] && [ $t -le 90000 ]; then     # ignore disconnected or nonsense readings
    up=0; [ $t -ge 43000 ] && up=1; [ $t -ge 46000 ] && up=2; [ $t -ge 49000 ] && up=3
    hold=0; [ $t -ge 41000 ] && hold=1; [ $t -ge 44000 ] && hold=2; [ $t -ge 47000 ] && hold=3   # 2 C hysteresis
    new=$level; [ $up -gt $level ] && new=$up; [ $hold -lt $level ] && new=$hold
    d=$((t-last)); [ $d -lt 0 ] && d=$((-d)); age=$((age+1))
    if [ $new -ne $level ] || [ $d -ge 1000 ] || [ $age -ge 10 ]; then
      eval "s=\$$((new+1))"; f=$((t%1000/100))
      $SEND $s quiet-therm $((t/1000)).$f >/dev/null && last=$t age=0
      level=$new
    fi
  fi
  sleep $EVERY
done
