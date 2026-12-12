# VoLTE on the One UI port: notes

## Problem
With Samsung IMS (`com.sec.imsservice`), VoLTE registered fine but every call ended about 1 second after it was
answered, in either direction. Samsung IMS talks to Samsung's RIL over an OEM IPC socket (`Connect_RILD`) to set up
call audio. That doesn't exist on this Qualcomm/Xiaomi vendor, so `AudioSession::Create` fails and the phone sends BYE.

## Fix: use Qualcomm IMS instead
The curtana vendor already runs the Qualcomm IMS daemons (`imsqmidaemon`, `imsdatadaemon`, `ims_rtp_daemon`) and
exposes `vendor.qti.hardware.radio.ims@1.x::IImsRadio`. Only the Android side was missing: `org.codeaurora.ims`.

Hurdles, in order:
1. **Shared libraries**: ims.apk needs `ims-ext-common`, `qti-telephony-hidl-wrapper` and `qti-telephony-utils`.
   They live in `/odm/framework`, declared in `/odm/etc/permissions`.
2. **Samsung PackageManager allowlist**: `Package is not in allowed list : org.codeaurora.ims`. Samsung only scans
   system apps listed in `<allowed-system-preload package=.../>` (any `etc/sysconfig` XML works, odm included).
3. **Privileged permissions**: an odm/vendor priv-app gets no framework privileged permissions
   ("isn't a vendorPrivileged permission"). So the app is mounted on system_ext, over an unused priv-app dir,
   with its privapp-permissions XML in a copy of `/system_ext/etc/permissions`.
4. **Native libs**: on system_ext the app must carry its own JNI libs, so they're stored uncompressed in the APK and it's re-signed.
5. **Binding**: `cmd phone ims set-ims-service -s 0 -c org.codeaurora.ims` silently sets an *empty* package on
   this ROM. You must pass the features: `-c -f 0,1` (EMERGENCY_MMTEL, MMTEL). RCS stays with Google.
   The override isn't persistent, so `/odm/etc/init/imsqc.rc` re-applies it after every boot.
6. **Samsung IMS must stay logged out**: disabling `com.sec.imsservice` makes it crash-loop (it's persistent),
   so don't. Instead, Samsung's VoLTE switch (`voicecall_type`) stays off. Samsung IMS then reports
   `NOT_TRIGGERED: USER_SETTINGS_OFF`, while the AOSP setting `volte_vt_enabled=1` and
   `persist.dbg.volte_avail_ovr=1` make the framework enable voice-over-LTE on the Qualcomm stack.

Result: MO calls go `DIALING → ALERTING → ACTIVE` as `ImsPhoneConnection` with `callRadioTech: 14` (LTE) and HD audio.
