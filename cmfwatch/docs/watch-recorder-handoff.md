# CMF Watch Pro 2 local audio handoff

Observed on curtana, One UI, 13 December 2026. Phone timestamps use IST.
No carrier call or assistant replacement is needed.

## Reproduction before automatic cleanup

Use Watch Recorder 1.0 and Tap Macros 4.1 with the Calls profile connected.
The original version of the helper returned immediately after seeing the session
flag. To repeat the experiment in a development build, omit the call to
`ProfileReset.schedule` after the recorder reports ready. Leave the phone unlocked
and confirm the dial code is assigned to Watch Recorder before testing.

1. Dial 45 on the watch. Call Toggles holds the redirection while Tap Macros checks
   that the radios are idle and the sole media device is the CMF. The watch owns
   the Bluetooth SCO link. At this point the watch still shows Dialing and the
   buttons are disabled. An Android foreground mic probe on the CMF input
   returned zeroes and `isClientSilenced() == true` for sources 7, 6 and 1.
2. While the link is up, register a self-managed phone account with a local
   `watchrec` URI and add a local incoming connection on this account. Set the
   connection to VoIP and ringing, wait 300 ms, mark active and request Bluetooth.
   The original dial request is still pending during this transition. Only after
   Android reports mode 3 and CMF communication audio, let Call Toggles cancel
   the original redirection. The watch now enables its in-call buttons.
3. The mic probe showed live CMF samples with `isClientSilenced() == false`.
   Volume changes reached the phone's voice stream. Watch mute never changed
   Telecom mute in this test. It produced all-zero input on the CMF mic while
   Android still reported an unsilenced recording. Unmute restored nonzero
   samples. Watch Recorder uses a 250 ms digital silence threshold.
4. Hang up on the watch. The phone received the command and released the
   connection. The watch kept its in-call screen, still sending HANGUP_CALL
   commands on later presses. This left a live control on the watch after the
   phone call count had reached zero, with no active audio. The duration of
   this state is unknown. Do not rely on it for real calls.

## Sanitized timeline from the installed app

| Local time | Observation |
|---|---|
| 19:25:08.416 | HFP reported one active call and call setup state 2. |
| 19:25:08.793 | One active call, call setup state 6. |
| 19:25:34–36 | The UI showed Paused and the file stayed at 129449 bytes. |
| 19:25:37.123 | First HANGUP_CALL arrived. |
| 19:25:37.164 | HFP reported zero active and held calls, setup state 6. |
| 19:25:37.182 | SCO disconnected. The headset profile stayed connected. |
| 19:25:37.191 | Recording stopped. The saved mono AAC file was 21.76 seconds. |
| 19:25:43.998 and 19:25:44.155 | Two more HANGUP_CALL events with no phone call. |
| 19:26:54.496–54.583 | Three more HANGUP_CALL events, 77 seconds after the first. |
| 19:27 | Telecom idle, mode normal, recording closed. Cycling just the CMF headset profile restored the watch UI. User confirmed. |

The overlapping calls may leave the watch's internal call list stale. The exact
firmware cause is unknown. A standalone phone-originated SCO session lasted
about half a second. A standalone incoming local call did not display on this
watch. A second outgoing connection during redirection failed. Samsung Voice
Recorder rejected both call modes, so the separate app writes AAC to MediaStore.

## Recovery

After the recording has stopped, confirm both Telecom and all SIMs are idle and
no SCO audio is active. Disconnect only the matching CMF headset using
`BluetoothHeadset.disconnect(device)`, wait for disconnection, then allow
about 1.3 seconds before reconnecting the same profile. Keep the bond,
Bluetooth adapter, reCMF BLE link and assistant default intact.

## Automatic recovery on the phone

Tap Macros starts an independent `ProfileReset` helper when the local session
signals readiness. It waits for the session file to disappear and checks for
idle Telecom, radios and audio before cycling the CMF Calls profile. The
19:30:56 recording saved successfully and the profile was connected again
by 19:30:59.878. The user confirmed recovery. A watch script also completed
with this cleanup at 19:37.

The user confirmed playback of both recordings on the CMF. Bluetooth logged
hang-up for 450 at 19:45:49.896 and 451 at 19:46:31.990. Both released the
player and the Calls profile reconnected. Neither playback ran to the end
of its file, so the automatic completion path still needs a full watch test.
