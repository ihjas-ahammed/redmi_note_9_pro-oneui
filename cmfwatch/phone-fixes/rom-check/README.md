# Health check for custom ROMs

* `rom-check.sh [serial]` checks any rooted or userdebug Android phone over adb in about 15 seconds. Read-only. It covers
  false memory pressure, stuck kernel tasks, wakelocks, looping services, missing HALs, uncompiled apps, CPU caps,
  the thermal HAL, log floods and native crashes.
* `kernel-lint.py KERNEL_SOURCE` finds the two merge mistakes described below. Run it before building or choosing a kernel.

Never read `/proc/vmallocinfo` by hand on an unchecked 4.14 kernel. `dumpstate` and libmeminfo also read it.

## Found on curtana, kernel 4.14.357-SuperPotato+2 (24 Dec 2026)

1. **Leaked lock.** `s_start()` in `mm/vmalloc.c` takes `vmap_purge_lock` and `s_stop()` never releases it. One UI starts
   `bugreportm` about 84 s after boot. It reads `/proc/vmallocinfo`, hangs for good and keeps `dumpstate_wakelock`, so the
   phone never deep-sleeps (11 h wakelock in 11 h uptime).
2. **Shared flag bit.** `PF_PERF_CRITICAL` and `PF_UMH` use the same bit as `PF_MEMSTALL` (0x02000000). 32 kernel threads
   count as permanently stalled on memory. PSI reads about 97% with 2.5 GB available and lmkd wakes up to 95 times a second.

Source fixes: `kernel/patches/0003-*` and `0004-*`. Binary fix for the shipped kernel: `kernel/binpatch/psi_vmap_fix.py`
(21 instructions, taken from compiler output). Image `kernel-src/boot-psi-vmap.img`, SHA-256 `647b2e98...`,
flashed and read back on 24 Dec 2026. First boot still pending.
Rollback: `~/miatoll-backups/boot-live-20261224-before-psi-vmap.img`, SHA-256 `e1d85295...`, from OrangeFox.

## After the first reboot

Run `rom-check.sh`. Expect plausible PSI, an almost idle lmkd, no stuck `dumpstate`, `qccsyshal` running and a skin
temperature in `dumpsys thermalservice`. Deep sleep should appear in `dumpsys batterystats` (uptime below realtime).

## Reboot evidence

* The leaked lock explains the `bpf_jit_free` workers seen stuck on Dec 13: freeing `VM_FLUSH_RESET_PERMS` memory takes it.
  The Dec 13 binary patch avoids that path. The Dec 13 watchdog dump does not mention the lock, so a link to the soft
  reboots is unproven. No watchdog restart has been recorded since the Chrome change that day.
* The Dec 23 20:28 reset was a long power-key hold after a frozen screen. See [the freeze recorder](../freeze-recorder/README.md).
* Vmalloc exhaustion is ruled out as a cause: 222,821 forks in 11.3 h use about 7 of 250 GB.
* `com.samsung.android.svcagent` crashes shortly after boot (`charAt` on an empty string). That starts the error report.
