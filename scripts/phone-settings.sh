#!/system/bin/sh
# Run as root on the booted phone (adb shell). Settings applied on top of the partitions.
# adb that survives reboots, over Wi-Fi and localhost (like LineageOS)
setprop persist.adb.tcp.port 5555
settings put global adb_enabled 1
settings put global adb_allowed_connection_time 0
settings put global development_settings_enabled 1
# hide Samsung "internal problem" dialogs
settings put global hide_error_dialogs 1
# CSC for Bixby / Galaxy Store
setprop persist.omc.sales_code INS; setprop persist.omc.country_code INDIA; setprop persist.omc.countryiso_code IN
# Hi Bixby wake-up model crashes the audio HAL in a loop on this DSP (mic lag, broken TTS)
pm disable-user com.samsung.android.bixby.wakeup
# AOD off (not supported well by this panel/vendor)
settings put system aod_mode 0; settings put system aod_charging_mode 0; settings put system aod_mode_before_psm 0
# VoLTE through Qualcomm IMS: framework says "VoLTE available"; Samsung IMS stays idle
setprop persist.dbg.volte_avail_ovr 1
content update --uri content://telephony/siminfo --bind volte_vt_enabled:i:1 --where "_id=1"
# Qualcomm IMS is bound on every boot by /odm/etc/init/imsqc.rc (disable: setprop persist.imsqc.off 1)
# Performance (persistent tuning lives in /odm/etc/perf.sh, run by /odm/etc/init/perf.rc)
setprop persist.log.tag W          # global log level: warnings+ (revert: setprop persist.log.tag "")
setprop persist.traced.enable 0    # perfetto daemon off
settings put global window_animation_scale 0.5
settings put global transition_animation_scale 0.5
settings put global animator_duration_scale 0.5
for p in com.wssyncmldm com.sec.android.soagent com.sec.android.easyMover com.sec.android.easyMover.Agent; do
  pm disable-user --user 0 $p     # Samsung FOTA / Smart Switch: useless on a port, always running
done
for p in com.android.systemui com.android.settings com.sec.android.app.launcher; do
  cmd package compile -m speed -f $p   # ship as "verify" (uncompiled) on this ROM
done
# Do NOT run "cmd package bg-dexopt-job" while using the phone: it plus a game caused system_server watchdog restarts.
