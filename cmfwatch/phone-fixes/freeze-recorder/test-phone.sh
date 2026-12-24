#!/usr/bin/env bash
# Runs the recorder on the phone with a fake power key: a short tap must be ignored, a hold must save one snapshot.
set -eu; cd "$(dirname "$0")"; A=(adb -s "${1:-192.168.31.2:5555}"); T=/data/local/tmp/frtest
"${A[@]}" push freeze-recorder.sh /data/local/tmp/fr.sh >/dev/null
timeout 50 "${A[@]}" shell "rm -rf $T; mkdir -p $T/bin; cat > $T/bin/getevent" <<'STUB'
#!/system/bin/sh
T=/data/local/tmp/frtest
case $1 in -lqc) while [ ! -e $T/event ]; do sleep 0.1; done; rm $T/event;; -lp) [ -e $T/held ] && echo 'KEY (0001): KEY_POWER*' || echo 'KEY (0001): KEY_POWER ';; esac
STUB
timeout 50 "${A[@]}" shell "T=$T; chmod 755 \$T/bin/getevent; n() { ls -d \$T/out/2* 2>/dev/null | wc -l; }
PATH=\$T/bin:\$PATH OUT=\$T/out sh /data/local/tmp/fr.sh & p=\$!; sleep 0.5
touch \$T/event; sleep 2.5; a=\$(n)
touch \$T/held \$T/event; s=\$(date +%s%N | cut -c1-13); while [ ! -e \$T/out/2*/done ]; do sleep 0.05; done; f=\$(( \$(date +%s%N | cut -c1-13)-s ))
while ! grep -q complete \$T/out/2*/done; do sleep 0.05; done; c=\$(( \$(date +%s%N | cut -c1-13)-s )); sleep 3; rm \$T/held; b=\$(n)
echo \"tap: \$a snapshots, hold: \$b snapshot; first data synced \$f ms after key down, all \$c ms\"; du -sk \$T/out | cut -f1; grep -c __switch_to \$T/out/2*/2-stacks.txt; wc -c \$T/out/2*/* | sed 's#.*/##;' | tr '\n' ' '
kill \$p; rm -rf \$T /data/local/tmp/fr.sh; [ \$a = 0 ] && [ \$b = 1 ] && echo && echo PASS || echo FAIL"
