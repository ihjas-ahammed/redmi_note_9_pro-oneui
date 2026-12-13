#!/bin/bash
# ui.sh dump | tap "Text" | shot
S="adb -s 192.168.31.2:5555"; P=/tmp/claude-1000/s/943245207281/scratchpad
case "$1" in
 dump) timeout 30 $S shell 'uiautomator dump /data/local/tmp/u.xml >/dev/null 2>&1; cat /data/local/tmp/u.xml' | grep -oE '(text|content-desc)="[^"]+"[^>]*bounds="[^"]+"' | sed -E 's/ (resource-id|class|package|checkable|checked|clickable|enabled|focusable|focused|scrollable|long-clickable|password|selected|index|hint|tooltip-text|drawing-order|important-for-accessibility|content-desc|text)="[^"]*"//g' ;;
 tap) c=$(timeout 30 $S shell 'uiautomator dump /data/local/tmp/u.xml >/dev/null 2>&1; cat /data/local/tmp/u.xml' | grep -oE "(text|content-desc)=\"$2\"[^>]*bounds=\"[^\"]+\"" | head -1 | grep -oE 'bounds="[^"]+"' | grep -oE '[0-9]+' | tr '\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}')
     [ -z "$c" ] && { echo "not found: $2"; exit 1; }; $S shell input tap $c; echo "tapped $2 at $c";;
 shot) timeout 30 $S shell screencap -p /data/local/tmp/s.png && $S pull /data/local/tmp/s.png $P/s.png >/dev/null && echo $P/s.png;;
esac
