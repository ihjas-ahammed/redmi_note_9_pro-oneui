# Samsung shortcut call screen

This filter targets the Redmi Note 9S running S911USQU8GZIF and
Samsung InCallUI 18.1.00.75. It leaves Samsung Phone as the default dialer,
Call Toggles as the call redirection service, and Bluetooth as the watch's
source of call controls. It changes presentation only. Android still needs
the pending Telecom call for the watch's audio and controls. Microphone
indicators, recording notifications and the actual macro apps are unchanged.

## Why this runs before Samsung creates a call model

In the Dec 14 trace, Telecom delivered the call to Samsung at 22:37:13.922
and sent the redirection to Call Toggles at 22:37:14.018. The following
morning the order reversed. Canceling a dial in the redirect service alone
cannot reliably prevent the earlier presentation or wake request.

Call Toggles 1.2 publishes a short-lived acknowledgement only for built-in
commands or after a successful exact macro lookup. The provider requires
READ_PRIVILEGED_PHONE_STATE and caller UID 1001. It accepts no dialled number
as input and writes no history. The latest acknowledgement expires after
three seconds. Changing the macro list requires no UI rebuild.

The filter handles the two Samsung UI callbacks for adding and removing a
call. It passes incoming calls, emergency numbers, non-telephone handles,
external calls, self-managed calls and existing active calls through directly.
It briefly defers an outgoing connecting call that matches the shortcut
syntax. The wait is at most one second. Unassigned short numbers can incur
that delay. A matching acknowledgement must be newer than the call's creation.
If dialing begins, the call becomes active, the number changes, or the provider
fails, presentation returns to Samsung. Each pending call has its own callback.
Neither the filter nor the provider can place, accept, end or redirect a call.

The watch dial and the phone dial use the same shortcut assignments.
The existing dark-screen helper remains available for non-call UI and
as a fallback. The phone may still wake for other reasons. Some macros
need Android to render the target app or accept gestures.

## Local build and checks

From the repository root, put a private copy of the matching InCallUI base
APK in `out/callui/incall.apk`. The script checks its SHA-256 and the hashes
of the three Maven libraries. Generated code, APKs and the local Samsung
copy stay in ignored output directories.

```sh
bash hotspot-bridge/build.sh
python3 phone-fixes/shortcut-ui/tests/run.py
bash phone-fixes/shortcut-ui/build.sh
```

The test exercises ShortcutGate with synthetic Android classes, including
overlapping calls, emergency handling, timeouts, state changes and stale
acknowledgements. The DEX build routes the two callbacks through the filter
and retains the Samsung implementations under new names. The compile-time
Samsung stub is excluded. The Android loader check in `tools/Verify.java`
uses a separate process and does not start the service or make a call.

The output `preview.apk` is an unsigned local build. It cannot
update the Samsung-signed phone package using Package Manager. Do not
uninstall the system phone UI or change the default dialer for this test.
A successful loader check does not verify live incoming-call presentation,
SCO, screen behavior or hands-free controls.

## Startup and recovery

On Dec 15 the user confirmed the revised RAM trial and requested persistence.
Before installing, we backed up the original signed Samsung app, the exact
working copy, Call Toggles, the previous recorder APK and the entire odmfix
partition outside Git. The private backup is under the sibling
`backups/shortcut-ui-20261215-*` directory. Check it with
`sha256sum -c SHA256SUMS` there. The image includes private device settings.

The running trial lasts until shutdown. Starting with the next normal boot,
`/vendor/odm/etc/init/cmf-shortcut-ui.rc` starts the matching shell script
in `/vendor/odm/etc` after Android reports boot complete. The script checks
the build, phone roles, file ownership, modes and all three APK hashes.
The exact tested copy is stored in `/data/adb/cmf-ui/preview.apk` (root,
0444 in a root-only 0700 directory). It runs with the phone app's privileges.
The script binds it in the 64-bit app launcher's mount namespace. Android's
package manager keeps the signed original. An already running call UI keeps
its loaded code until the next process launch. The script never interrupts
a call or restarts an app. A changed build, role or APK skips activation.

The monitor checks Android crash and ANR events for InCallUI. A match creates
`/data/adb/cmf-ui/disabled` and detaches the filter for future launches.
This is best effort. If regular call controls misbehave, use root ADB to
disable startup, then reboot when safe. No partition restore is required.

```sh
adb shell 'touch /data/adb/cmf-ui/disabled'
```

After a normal reboot, check with root ADB.

```sh
adb shell 'getprop init.svc.cmf-shortcut-ui; logcat -d -s CMFShortcutUI | tail -10'
adb shell 'grep -F /adb/cmf-ui/preview.apk /proc/$(pidof zygote64)/mountinfo'
adb shell 'cmd telecom get-default-dialer'
```

Expect a running monitor, one matching mount and Samsung Phone. When disabled,
expect no matching mount. The original SHA-256 is
`19b1c9aca978d6346ef014b6e99c49afe88ee4f8e0d56491d25f419a6aa32f5e`.
The exact Dec 15 filter SHA-256 is
`ad02f477c0d091ab883593de222c68a4525016b2f08e8988bd10ceeb18a9226d`.
Rebuilding can change the digest. Recheck compatibility before any replacement.

The installed files matched the source, the previous init files matched
their backup, and odmfix returned to read-only. In an isolated copy of the
app launcher's mount namespace, the startup script loaded both Samsung
callbacks and the filter under ART. A simulated monitor match restored the
original digest and prevented a second activation. The actual init trigger
and post-reboot watch behavior still need a normal boot.

## Dec 15 live results (IST)

The first trial still launched InCallActivity at 07:37:16. The revised
build uses a single grep over the macro metadata, preserves the first exact
match, and logs timing without numbers in ShortcutUI. All 14 assigned codes
matched their original names. The initial miss was consistent with a timeout
but the first build lacked timing logs to confirm that.

* At 07:41:06 the phone was asleep. Call Toggles accepted the recorder code
  in 180 ms. The UI confirmed the shortcut at 07:41:06.530. The local watch
  connection became active at 07:41:08.781. The next display wake was the
  power button at 07:41:13.769. The watch session ended at 07:41:15.283.
* At 07:41:22 the UI arrived first. It received the acknowledgement at
  07:41:22.861, and recording connected again. The user confirmed no
  Samsung call screen. No call UI crash was observed.
* Ordinary calls, emergency handling and other shortcut families were
  checked in simulation only. No live carrier call was placed for testing.
  This test did not verify the saved audio.
