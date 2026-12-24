# Skin temperature for Android

The vendor image has no thermal HAL, so apps, jobs and dexopt never learned that the phone was hot. `thermal-bridge.sh` reads
`quiet-therm-usr` every 30 s while the phone is awake and passes it to `cmd thermalservice inject-temperature`.

LIGHT from 43 C, MODERATE from 46, SEVERE from 49, each cleared 2 C lower. It never reports more than SEVERE, because Android
powers off at SHUTDOWN. The thresholds are our choice, not Xiaomi's. The kernel and thermal-engine still do the real protection.
`getThermalHeadroom` still needs a real HAL. One was not added: a declared HAL that fails to start can block boot.

`bash test.sh` simulates warm-up, cool-down and bad readings. Installed on odmfix as `etc/thermal-bridge.sh` and
`etc/init/thermal-bridge.rc`. Disable: `setprop persist.thermalbridge.off 1` and reboot. Boot start is untested until the next reboot.
