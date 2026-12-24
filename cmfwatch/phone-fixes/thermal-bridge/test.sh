#!/usr/bin/env bash
# Simulates a warm-up and cool-down with bad readings mixed in. Needs no phone.
set -eu; cd "$(dirname "$0")"; w=$(mktemp -d); trap 'kill $p 2>/dev/null; rm -rf "$w"' EXIT
printf '#!/bin/sh\necho "$1 $3" >> %s/out\n' "$w" > $w/send; chmod +x $w/send; echo 36000 > $w/t
SENSOR=$w/t SEND=$w/send EVERY=0.05 sh thermal-bridge.sh & p=$!
for t in 36000 42900 43000 41500 40900 46200 44100 43900 49500 120000 -40000 junk 47000 46900 30000; do echo $t > $w/t; sleep 0.2; done
got=$(awk '$1!=l{printf "%s@%s ",$1,$2; l=$1}' $w/out)
want="NONE@36.0 LIGHT@43.0 NONE@40.9 MODERATE@46.2 LIGHT@43.9 SEVERE@49.5 MODERATE@46.9 NONE@30.0 "
[ "$got" = "$want" ] && echo "PASS $got" || { echo "FAIL got  $got"; echo "     want $want"; exit 1; }
