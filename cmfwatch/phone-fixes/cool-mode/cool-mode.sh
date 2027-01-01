#!/system/bin/sh
# When the phone is warm enough for the touch and shadow fault of its screen: brightness to 10% and a slower CPU, until it
# has cooled down. Brightness the user sets meanwhile stays; adaptive brightness is on again afterwards. Off at once: setprop persist.coolmode.off 1
ON=${ON:-385} OFF=${OFF:-370}                 # battery, 0.1 C. Fault seen at 390 to 397, fine at 370 (1 Jan 2027)
DIM=${DIM:-26} EVERY=${EVERY:-30} DIR=${DIR:-/data/cool-mode}
CPU=${CPU:-/sys/devices/system/cpu} TEMP=${TEMP:-/sys/class/power_supply/battery/temp}
SET=${SET:-"timeout 5 settings"} OFFPROP=${OFFPROP:-"getprop persist.coolmode.off"}
NOTE=${NOTE:-"timeout 5 cmd notification post -t"}
say() { log -t cool-mode "$1" 2>/dev/null; }
num() { case $1 in ''|*[!0-9]*) return 1;; esac; }

caps() {  # $1 = slow: about 70% and 55%; else what the CPU can do
  for c in "0 1248000" "6 1267200"; do
    f=$CPU/cpu${c% *}/cpufreq; v=${c#* }
    [ "$1" = slow ] || read -r v < $f/cpuinfo_max_freq
    read -r n < $f/scaling_max_freq
    if [ "$1" = slow ]; then [ $n -gt $v ] && echo $v > $f/scaling_max_freq   # never lift a lower limit of thermal-engine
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
  say "on at $t"; $NOTE "Cooling down" cool-mode "Screen 10%, slower CPU until the battery is at $((OFF/10)) C" >/dev/null 2>&1
}
finish() {
  read -r b m < $DIR/state
  caps full
  now=$($SET get system screen_brightness)
  [ "$b" != 0 ] && [ "$now" = $DIM ] && $SET put system screen_brightness $b   # not touched by the user
  $SET put system screen_brightness_mode 1    # the user wants adaptive brightness whenever the phone is cool
  rm -f $DIR/state; on=0
  say "off at $t"; $NOTE "Cooled down" cool-mode "Screen and CPU are back to normal" >/dev/null 2>&1
}

mkdir -p $DIR; chmod 700 $DIR; on=0 hits=0 t=0
if [ -f $DIR/state ]; then                    # it ended while on: go on, or put things back
  read -r t < $TEMP; num "$t" && [ $t -gt $OFF ] && on=1 || finish
fi
trap '[ $on = 1 ] && finish; exit 0' TERM INT HUP
while :; do
  read -r t < $TEMP
  if [ "$($OFFPROP)" = 1 ]; then [ $on = 1 ] && finish; hits=0
  elif num "$t" && [ $t -ge 100 ] && [ $t -le 700 ]; then
    if [ $on = 0 ]; then [ $t -ge $ON ] && hits=$((hits+1)) || hits=0
    else [ $t -le $OFF ] && hits=$((hits+1)) || hits=0; fi
    if [ $hits -ge 2 ]; then hits=0; [ $on = 0 ] && begin || finish   # two readings in a row
    elif [ $on = 1 ]; then caps slow; fi                              # other services lift it again
  fi
  sleep $EVERY & wait $!
done
