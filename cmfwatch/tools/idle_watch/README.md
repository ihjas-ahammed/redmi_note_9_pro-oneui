# CMF Watch Pro 2 without a call

Tap Macros 4.13 and patched reCMF 0.2.453 implement an opt-in key reader based on the JX402 1.0.0.73 image. Audio is a separate research topic, currently paused. The key reader never requests a call, microphone, factory mode or firmware change.

## Try the keys

1. Check reCMF is connected. Open **Tap Macros → Watch keys → Test keys**. Wait for **Listening**. Turn several steps clockwise and counterclockwise, then click once. Compare the count and last code with your movements. Test mode runs for up to two minutes and performs no mapped actions.
2. Tap **Stop**. Tap a mapping row and choose a macro, app, scroll direction or Android key. Extra codes observed in this process appear as their hexadecimal values. Assignments persist. Select **No action** to remove one.
3. Choose **Run** for a session of up to 15 minutes. The phone must be awake and unlocked to trigger actions. Stop with the panel or notification. Stop prevents further mappings. A macro already running has its own floating Stop. The watch can still act on every input locally. Avoid sensitive mappings because events can arrive late. The phone drops bursts within 120 ms and ignores inputs while a previous command or macro is running.

The [panel](../../tap-macros/KeyPanel.java) and [foreground service](../../tap-macros/WatchKeys.java) are in Tap Macros. [CrownLink](../../recmf-patch/java/qr/CrownLink.java) receives package-identified commands while reCMF is authenticated and sends only state and key codes through a per-session Messenger. The receiving service checks the reCMF UID. Start enables notifications through the normal GATT queue. Stop requests stream termination and disables notifications. A disconnect ends the session. Start again after reconnecting. Hardware timing and key delivery still require a live test.

The user's goal requires zero carrier and local Telecom calls, the usual watch face and navigation, and a usable phone with normal media routing. Treat Android remaining in `MODE_NORMAL` as a separate requirement. No result below establishes all of these together.

## Why the existing shortcuts don't suffice

[Presenter and music](../../README.md) use the watch's in-call controls. [Watch Recorder](../../docs/watch-recorder-handoff.md) uses a local call and recorded an earlier standalone phone SCO connection lasting about half a second. [Muse Watch](../../muse-bridge/Click.java) already requests voice recognition but sets `MODE_IN_COMMUNICATION` in mic mode. [Trigger](../../muse-bridge/Trigger.java) can open Muse when mic mode is off. Leave the default assistant and codes 1, 9 and 45 alone.

A read-only check on curtana found the CMF in the available communication devices at mode 0, an idle headset audio state, and the log and shell characteristics in Android's GATT cache. An available headset does not demonstrate a working audio stream. The installed watch build remains unverified.

## Crown and keys

The useful record comes from the main input handler at `0x10054F6C`, before the screen and timing checks at `0x10054FBA`. With the stock logging levels the emulated output includes a line like `[1234][os][I][84]:  0x1e 1200 on:1`. The launcher separately logs `view 16, key 0x1e` at line 865. Decode only the first source to avoid duplicates.

| Key word | Interpretation in this image |
|---|---|
| `0x1E` / `0x1F` | Clockwise / anticlockwise. The launcher names both at `0x1005DD0E` and `0x1005DD30`. |
| `0x04000001` | Short release candidate for crown click. The stopwatch labels this KEY_POWER and the launcher handles it as a navigation action. |
| `0x04000007` | KEY_MENU in the stopwatch handler. Physical generation on this model is unconfirmed. |
| `0x00200001` / `0x00400001` | Longer hold states for key 1. The latter reaches the long-six-second save path. Leave system actions alone. |

Preserve the full key word for other phases. The encoder callback at `0x1014B244` updates a direction word, accumulates local movement and separately posts filtered events through `0x10148A9C`. Nine synthetic, spaced reports yielded three key messages. This ratio is specific to the test. No guarantee of one message per detent, delivery during sleep, or every touchscreen action. Mirroring leaves local actions active, so a click may still open the watch menu.

The AT handlers `GETENCODERSTATUS` and `GETKEYSTATUS` read snapshots at `0x100EAC1C` and `0x100EA408`. Repeated polls see the same direction. The standalone key query tests only the low byte of a cached key word. It conflates press phases. The combined query also checks the second byte. The HID descriptor at `0x10247029` has a mouse output report and consumer input bits, with no wheel input field.

### Transport and decoder

The patch uses the existing reCMF `CmfConnection` after authentication. Its `enqueue` serializes GATT operations. The Android callback routes only the diagnostic UUID directly to the decoder to preserve fragment order. All other notifications continue through reCMF.

| Role | UUID |
|---|---|
| Log service | `e49a3001-f69a-11e8-8eb2-f2801f1b9fd1` |
| Write | `e49a3002-f69a-11e8-8eb2-f2801f1b9fd1` |
| Notify | `e49a3003-f69a-11e8-8eb2-f2801f1b9fd1` |

The firmware's service table at `0x101EAEAC` identifies these UUIDs. The offline test feeds `1d 10 81 05 00 00 02 00 20 00` to the stream parser at `0x1005D26C`. It registers a live log callback. Changing the last two bytes to `21 00` removes it. These are state changes. No dump, shell command or prepare operation is needed for this parser test.

The reply begins with `1d 10 81`. Live packets use `1d f0 81`, a little-endian body length, type zero, a little-endian payload length and up to 504 data bytes. Records can span packets. [CrownDecoder](CrownDecoder.java) accepts arbitrary fragments, emits only key words, and ignores other records. Reset on disconnect and close the session on a framing error. The stream may contain sensitive data. Never persist the raw bytes, forward the logs, or use diagnostic messages to authorize actions.

**Latency matters.** At `0x1005CD9C` a drain with only a partial first block returns immediately. A full block lets it drain the partial tail too. The host test delivered 13 of 24 synthetic main inputs before stop. The rest remained buffered. A quiet watch could deliver a burst well after a turn. The stream also takes a wake lock on open. Measure isolated clicks, quick reversals, sleep and battery draw before using this for scrolling. If unacceptable, a dedicated BLE notification from the input dispatcher is the firmware option to prototype in an emulator.

## Mic and speaker

The key distinction is between the HFP control connection and permission to open SCO, the headset audio channel.

1. HFP initialization at `0x1015D684` leaves the two permission bits at `0x20`. The adapter checks its allow bit at `0x10179556`. A phone voice-recognition indication (event 15, value 1) sets the assistant state but did not open that gate in isolation.
2. A watch-side voice request (event 15, value 2) enables SCO before the watch sends `AT+BVRA=1`. The assistant view cleanup at `0x100AD3C8` sends operation 126 with value 1. With voice active and the timing guard clear this requests voice stop. Simply leaving that view is unreliable.
3. The stock **SETAPMODE** handler at `0x100E9A34` accepts arguments 1 and 0. In emulation, enabling it sets two voice processing flags and goes through operation 48 to `0x1015D634`. This forces the SCO allow bit in the actual adapter structure and requests BLE advertising stop. It does not itself start a call or an audio stream.
4. With that bit set, the simulated phone voice indication followed by an accepted single-device SCO connection produced app events 26, 22, 26, 13. The player at `0x10056318` passed both stream handles to the media backend and requested play. Event 22 sets a flag that skips the normal call-view update at `0x100561A0`. Other system events, the display, Bluetooth timing and audio hardware were outside this test.
5. SCO disconnect alone left the override enabled. The explicit off path cleared the tested flags and requested advertising restart. This is not a full state restore. The actual effects on audio quality, re-advertising, existing connections, reboot and incoming calls are unknown. **Do not enable AP mode on the daily watch without a tested way to reach its off path if BLE drops.**

### Hardware validation still needed

First confirm the watch version. Test keys independently in a short opt-in session with no actions attached. Compare turn counts, click phases, delay, normal watch navigation and continued reCMF sync. Before any factory setting trial, validate independent recovery on a bench device. Test phone voice recognition alone first, with no dial, no assistant replacement, no forced audio mode and no active call. Only compare the factory path if needed and approved.

Use the paired CMF specifically. Android documents [startVoiceRecognition](https://developer.android.com/reference/android/bluetooth/BluetoothHeadset#startVoiceRecognition(android.bluetooth.BluetoothDevice)) as requesting the voice channel. Wait for audio connected. For an explicit communication route, [setCommunicationDevice](https://developer.android.com/reference/android/media/AudioManager#setCommunicationDevice(android.media.AudioDeviceInfo)) selects a matching source too. Check [actual routes](https://developer.android.com/reference/android/media/AudioRouting#getRoutedDevice()) on a running AudioRecord and AudioTrack. Use a visible, time-limited microphone level test with no saved samples and a quiet test tone. Stop on route loss, an incoming call or any fallback to the phone. Check actual sound, mic response, Android mode, media destination and both screens. Release owned resources and verify recovery. A call-free session can still change Android routing or show the mic indicator.

## Reproduce offline

From the project root with the extracted stock image and JDK 11 or later, run

```sh
venv/bin/python -m pip install --target out/idle/lib unicorn==2.1.4
PYTHONPATH=out/idle/lib venv/bin/python tools/idle_watch/check.py
```

[check.py](check.py) verifies the application hash, then executes selected Thumb routines in Unicorn. It supplies synthetic state, substitutes ROM formatting, queues, timers, hardware and media endpoints, and passes synthetic firmware packets to the Java test. It does not boot a whole watch, connect to a radio, record audio, or install anything.
