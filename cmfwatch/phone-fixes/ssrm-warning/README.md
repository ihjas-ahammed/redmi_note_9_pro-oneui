# "SSRM Warning: Fails to parse DEFAULT policy XML"

Popup shown once per boot by Samsung's Device Health service (`com.sec.android.sdhms`, a system app
that cannot be disabled: package protection re-enables it).

**Cause.** The ROM is a Galaxy S23 build; its floating feature names the thermal policy
`siop_dm1q_sm8550`. SDHMS loads two encrypted policy assets in order (`siop_default`, then
`siop_model`). `siop_model` has no `<levels>` section, which clears the levels the first file
supplied, so `SiopExpression.t` throws `Levels are null.`; the fallback (`ssrm_default`) also fails
and SDHMS shows a plain `AlertDialog` (window type 2009, built in SDHMS class `n5.f1.M`).
Logcat: `SDHMS:k : Error occurred while parsing siop doc : Levels are null.`

SDHMS skips the parse only on MediaTek platforms or factory binaries, so there is no clean switch.
Side effect: it also retries `fail to get seh thermal HAL` every few seconds.

**Options:** tap "I got it" (once per boot); auto-dismiss at boot (not done); rebuild the app with a
policy that has `<levels>` (replacing a signed system app; risky, not done).

`decrypt_siop.py` decrypts the assets (`unzip` them from the APK's `assets/`).
