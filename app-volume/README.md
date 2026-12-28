# App Volume

A small app that adds one slider per app beside One UI's own volume panel. SystemUI is not changed (it is on a read-only
partition). Works on the One UI 9 port with adb root on 127.0.0.1:5555.

## Use

- Open the volume panel while an app plays or is paused: its slider is on the left, same size and look. Up to 5 apps.
- Drag to change, tap to go there, tap the icon to mute and back.
- It leaves together with the panel and hides when the panel is opened wide with "…".
- Volumes are kept per app. An app that was turned down keeps its slider while it is open, so it can be turned up again.
- A muted app (0) no longer turns other music down. Samsung allows this for one app only: the one muted last.
- To remove: put all apps back to full, then uninstall.

## Parts

| File | Job |
|---|---|
| `PanelService` | Accessibility service: finds the panel's window, shows, moves and removes the sliders |
| `Pill` | Draws one slider with SystemUI's sizes and colours |
| `Helper` | Root process: lists the players, sets volumes, ignores the muted app's audio focus. Ends with its connection |
| `Link`, `AdbShell` | Start the helper over local adb and talk to it |

Build with `./build.sh` (makes a signing key the first time; never commit it), install, then switch on App Volume under
Accessibility.

## Found out on the way

- `IAudioService.setAppVolume(uid, 0..100, package)` really changes the level in the mixer, but only root or a privileged app
  may call it. The system forgets it, so saved volumes are set again whenever the helper starts.
- The panel's accessibility title is SystemUI's `volume_panel_view_title` ("Volume"), not the window name `VolumePanelWindow`.
- New windows are reported up to half a second late, `VOLUME_CHANGED_ACTION` within about 5 ms. So the 3 s until the panel
  leaves are counted from the volume change. It then slides out in 350 ms with `PathInterpolator(0.7, 0, 0.83, 0.83)`.
- At full or zero volume more key presses change nothing and send no message: ours then waits until the panel is gone.
- The fill is a whole pill pushed down, solid at its top and 40 % at its end. It is plain white and the icon orange only while
  the loud volume warning is on. Normal icon colour: `#252525`.
- While a finger is on ours, `ADJUST_SAME` with `FLAG_SHOW_UI` asks the panel to stay.
- Muted apps still request audio focus "may duck". `setAudioServiceConfig("sound_assistant=1;ignore_audio_focus=1;
  uid_for_soundassistant=<uid>")` grants them without telling the others. Set only while the app holds no focus, else the
  music could stay turned down.
- The shell that starts the helper has to live a moment longer (`sleep 0.4`), or the helper dies with it.

## Not tested yet

Volumes after a reboot, night colours, landscape, during a call, whether the panel stays while a slider of ours is held, and
whether both leave at exactly the same moment since the timing fix.
