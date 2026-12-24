#!/system/bin/sh
# Applied twice: right after boot and again later, because vendor/Samsung scripts reset some values.
# Disable with: setprop persist.perf.off 1
[ "$(getprop persist.perf.off)" = 1 ] && exit 0
apply() {
  setprop db.log.slow_query_threshold 100000   # stop per-query SQLite logging (~800 lines/s)
  for t in APM_AudioPolicyManager ClatdController ConnectivityManager ConnectivityService IptablesRestoreController NetworkLogger; do
    setprop log.tag.$t W
  done
  for t in libnav FeatureUtil; do setprop log.tag.$t S; done   # display/feature log floods, no function
  [ "$(getprop init.svc.qccsyshal)" = running ] || setprop ctl.start qccsyshal   # GPS assistance (xtra-daemon) waits for it forever
  setprop ctl.stop ss_conn_daemon2_service   # needs /dev/android_ssusbcon (Samsung hardware); restarted every 5 s
  echo "3 4 1 3" > /proc/sys/kernel/printk
  echo 150 > /proc/sys/vm/watermark_scale_factor  # ROM: 1 (~3 MB low/high gap) -> constant direct-reclaim stalls
  echo 100 > /proc/sys/vm/swappiness              # ROM: 160
  echo 60  > /proc/sys/vm/vfs_cache_pressure      # keep dentries/inodes cached
  echo 0 > /proc/sys/net/core/bpf_jit_kallsyms   # JIT symbol registry: extra global lock per process start/exit
}
apply; sleep 120; apply
log -t perf "applied"
