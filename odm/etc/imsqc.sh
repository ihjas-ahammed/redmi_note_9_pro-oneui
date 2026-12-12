#!/system/bin/sh
# Bind Qualcomm IMS for VoLTE. Disable with: setprop persist.imsqc.off 1
[ "$(getprop persist.imsqc.off)" = 1 ] && exit 0
sleep 25
for i in 1 2 3 4 5 6; do
  /system/bin/cmd phone ims set-ims-service -s 0 -c -f 0,1 org.codeaurora.ims >/dev/null 2>&1
  sleep 5
  [ "$(/system/bin/cmd phone ims get-ims-service -s 0 -c)" = org.codeaurora.ims ] && { log -t imsqc "bound org.codeaurora.ims"; exit 0; }
  sleep 10
done
log -t imsqc "failed to bind"
