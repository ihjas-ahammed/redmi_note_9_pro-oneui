#!/bin/bash
# undo batch2 + batch3 (knox core) + settings changes
A="adb -s 192.168.31.2:5555"
for f in batch2.txt batch3.txt; do [ -f $f ] && while read p; do [ -n "$p" ] && $A shell pm enable --user 0 $p </dev/null; done < $f; done
$A shell 'settings put global window_animation_scale 1.0; settings put global transition_animation_scale 1.0; settings put global animator_duration_scale 1.0'
echo "restore edge/AOD from settings_before.txt if wanted"
