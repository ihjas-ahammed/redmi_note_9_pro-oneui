# Muse Watch

This Android helper handles VOICE_COMMAND from callers with Android's BLUETOOTH_PRIVILEGED permission. Since 1.6 only the CMF watch can start or end anything: Bluetooth names the headset that asked, and requests from other headsets (earbuds) are dropped. The phone's ASSISTANT role is separate.

Trigger requests normal keyguard dismissal. If Android requires authentication, unlock within 30 seconds. Canceling dismissal stops the request. The helper never stores credentials. After launching Muse (com.facebook.aura), the accessibility service looks for its enabled, visible call button for up to 7.5 seconds. It attempts one click, with no coordinate fallback. The helper requests no network permission. Muse handles microphone audio and network traffic.

To disable automatic calls, turn off Muse Watch under Accessibility → Installed apps. Clear its defaults in Android app settings to bring back the headset chooser, or uninstall Muse Watch. To undo the separate assistant changes, choose None under Default apps → Digital assistant and revoke Muse microphone access if desired.

Build with bash build.sh from this folder. Requires Android 35 android.jar here, Android build tools under ../../sdk/android-16 and a JDK. Keep key.p12 and key.pass private for signed updates.

## Watch audio on this phone

Version 1.5 requires Android 12 or newer. It uses Bluetooth Connect and Modify Audio Settings to request the paired CMF Watch Pro 2 headset voice channel before tapping Call. It releases its request after communication ends. Without a matching route, Muse may use the phone speaker.

On the tested curtana ROM the active vendor policy lacked AUDIO_DEVICE_OUT_BLUETOOTH_SCO (0x10). The original headset sink is retained. The local test adds a separate generic SCO sink and route. Android reported the CMF output as type 7 and the headset audio state as connected (12) during a Muse call.

## Startup on the current One UI port

The initial test mounted a file from /data/local/tmp. The persistent version uses two new files on the existing odmfix partition. The rule in /vendor/odm/etc/init/muse-audio.rc binds /vendor/odm/etc/muse-audio.xml over /vendor/etc/audio_policy_configuration_sec.xml during post-fs, before the audio server starts. It only applies on curtana build S911USQU8GZIF. The original vendor image and the camera partition stay unchanged. No computer is required at boot.

The source copies are audio/muse-audio.rc and audio/test.xml. The pre-install partition backup is ~/miatoll-backups/odmfix-before-muse-20261213-075505.img. To disable the rule, rename muse-audio.rc to muse-audio.rc.disabled on odmfix while mounted writable, restore read-only mode and reboot. The old overlay.sh helper was for the temporary test only.

Verify after startup with bash audio/check-boot.sh. The audio policy can load before the first unlock. The Android helper and Muse may require a first unlock after reboot. The Calls profile must be connected for the watch to appear as a communication device. Check with adb shell dumpsys activity service dev.local.musebridge/.Click and look for type=7 CMF=true.

## Toggle and pairing in version 1.5

A second VOICE_COMMAND during a helper-started call looks for Muse's hatch-voice-end-call-button. It never uses the start button as a fallback. A second request before the first click cancels the pending start. The watch test confirmed End Call and Bluetooth voice-channel release.

Pairing.java runs after BOOT_COMPLETED and when the accessibility service connects. It checks every five seconds for up to four minutes for the reCMF Bluetooth LE link and an unlocked screen. On first setup it pins the watch address privately in app preferences. Existing Android bonds are left intact. If the bond is missing, it requests Android pairing once per boot. Confirm Android's prompt if shown. Android manages the Calls profile after bonding. The helper does not force a manually disabled profile, reset Bluetooth or start Muse at boot.

In testing, Android had zero bonds after an Android framework restart. A request while locked timed out. Version 1.5 waits for unlock. The live pairing test succeeded, Calls connected, and the toggle worked. A full reboot on 2026-12-13 confirmed the policy mount, the assistant defaults and the automatic startup of both services. The ROM lost the bond again. Muse Watch requested pairing after unlock, Samsung displayed a confirmation dialog, and the watch returned to the communication device list after pairing.
