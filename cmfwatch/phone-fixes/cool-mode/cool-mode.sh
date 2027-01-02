#!/system/bin/sh
# When the touch chip of this screen reports fault taps (touches without a finger position): brightness to 10% and a slower
# CPU, until they stop. Only by day (10 to 18 h): the user never has the fault at night. Brightness the user sets meanwhile stays; adaptive brightness is on again afterwards. Off at once: setprop persist.coolmode.off 1
ON=${ON:-12} OFF=${OFF:-4}                    # fault taps: on from 12 in 2 minutes, off at 4 or fewer in 3 minutes
FROM=${FROM:-10} TO=${TO:-18} HOUR=${HOUR:-"date +%H"}   # hours of the day in which it may be on
DIM=${DIM:-26} EVERY=${EVERY:-20} DIR=${DIR:-/data/cool-mode}
CPU=${CPU:-/sys/devices/system/cpu} LIT=${LIT:-/sys/class/backlight/panel0-backlight/brightness}
TEMP=${TEMP:-/sys/class/power_supply/battery/temp}
SET=${SET:-"timeout 5 settings"} OFFPROP=${OFFPROP:-"getprop persist.coolmode.off"}
# The notification with the off buttons is Tap Macros' (CoolNote). It writes DIR/pause and wakes this script with USR1.
NOTE=${NOTE:-"timeout 5 am broadcast -f 0x10000020 -n dev.local.macros/.CoolNote --es state"}
say() { log -t cool-mode "$1" 2>/dev/null; }
# Fault taps in the last $1 seconds, from the log of the touch driver.
kernel() {
  read -r u x < /proc/uptime
  dmesg | grep -E "no touch point information|abnormal touch data" | tr -d '[]' | awk -v from=$((${u%.*}-$1)) '$1 >= from { n++ } END { print n+0 }'
}
COUNT=${COUNT:-kernel}
day() { h=$($HOUR); h=${h#0}; num "$h" && [ $h -ge $FROM ] && [ $h -lt $TO ]; }
paused() { u=0; [ -f $DIR/pause ] && read -r u < $DIR/pause; num "$u" && [ $(date +%s) -lt $u ]; }
num() { case $1 in ''|*[!0-9]*) return 1;; esac; }

caps() {  # $1 = slow: about 70% and 55%; else what the CPU can do
  for c in "0 1248000" "6 1267200"; do
    f=$CPU/cpu${c% *}/cpufreq; v=${c#* }
    [ "$1" = slow ] || read -r v < $f/cpuinfo_max_freq
    read -r q < $f/scaling_max_freq
    if [ "$1" = slow ]; then [ $q -gt $v ] && echo $v > $f/scaling_max_freq   # never lift a lower limit of thermal-engine
    else echo $v > $f/scaling_max_freq; fi
  done
}
begin() {
  b=$($SET get system screen_brightness); m=$($SET get system screen_brightness_mode)
  num "$b" && num "$m" || { say "brightness not readable"; b=0 m=0; }
  [ $b -gt $DIM ] || b=0                      # already that dark: leave it
  echo "$b $m" > $DIR/state                   # so that it is put back even after a restart
  if [ $b != 0 ]; then
    [ $m = 0 ] || $SET put system screen_brightness_mode 0
    $SET put system screen_brightness $DIM
  fi
  caps slow; on=1
  say "on: $n fault taps"; note on; $NOTE on >/dev/null 2>&1
}
finish() {
  read -r b m < $DIR/state
  caps full
  now=$($SET get system screen_brightness)
  [ "$b" != 0 ] && [ "$now" = $DIM ] && $SET put system screen_brightness $b   # not touched by the user
  $SET put system screen_brightness_mode 1    # the user wants adaptive brightness whenever all is well
  rm -f $DIR/state; on=0
  say "off"; note ${1:-off}; $NOTE off >/dev/null 2>&1
}

note() {  # time, what, fault taps, battery: to find better limits. No positions.
  read -r c < $TEMP; echo "$(date '+%m-%d %H:%M:%S') $1 $n $c" >> $DIR/log
  [ $(wc -l < $DIR/log) -gt 2000 ] && tail -n 1000 $DIR/log > $DIR/log2 && mv $DIR/log2 $DIR/log
}

mkdir -p $DIR; chmod 700 $DIR; on=0 n=0 calm=0 was=0
[ -f $DIR/state ] && on=1 && $NOTE on >/dev/null 2>&1   # it ended while on: go on until all is well
echo $$ > $DIR/pid
trap : USR1                                   # only ends the wait below
trap '[ $on = 1 ] && finish; exit 0' TERM INT HUP
while :; do
  read -r lit < $LIT
  if [ "$($OFFPROP)" = 1 ] || ! day; then [ $on = 1 ] && finish
  elif paused; then [ $on = 1 ] && finish by-hand; was=0   # the user sees that the screen is fine
  elif [ $on = 0 ]; then
    if [ "$lit" != 0 ]; then                  # nobody touches a dark screen
      n=$($COUNT 120); num "$n" || n=0
      [ $n -gt 0 ] && [ $n != $was ] && note seen
      was=$n
      [ $n -ge $ON ] && begin && calm=0
    fi
  else
    caps slow                                 # other services lift it again
    n=$($COUNT 180); num "$n" || n=99
    calm=$((calm+1))
    [ $calm -ge 9 ] && [ $n -le $OFF ] && finish && was=0   # at least 3 minutes
  fi
  sleep $EVERY & wait $!
done
