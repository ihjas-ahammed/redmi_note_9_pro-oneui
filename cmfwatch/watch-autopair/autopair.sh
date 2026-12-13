#!/system/bin/sh
# Pairs the watch (root helper drops to uid 1000 and confirms the request itself).
# MAC is read from autopair.mac next to this script (one line), kept out of the repo.
MAC=$(cat /vendor/odm/etc/autopair.mac 2>/dev/null)
JAR=/vendor/odm/etc/autopair.jar
[ -n "$MAC" ] || { log -t autopair "no autopair.mac"; exit 0; }
sleep 20
log -t autopair "start"
# Retry forever: after try n, wait 15*n seconds (capped at 10 min). The watch may be out of range,
# off, or busy with reCMF.
n=0
while :; do
  n=$((n+1))
  CLASSPATH=$JAR app_process /system/bin dev.local.autopair.AutoPair $MAC 45 >/dev/null 2>&1 && { log -t autopair "bonded after $n tries"; exit 0; }
  d=$((15*n)); [ $d -gt 600 ] && d=600
  log -t autopair "try $n failed, retry in ${d}s"
  sleep $d
done
