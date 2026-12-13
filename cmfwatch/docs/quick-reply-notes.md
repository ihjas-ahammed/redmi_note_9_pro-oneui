# CMF Watch Pro 2: WhatsApp quick replies (research notes, in progress)

Goal: pick a canned reply on the watch and have the phone send it through the
notification's reply action. Nothing X does this; reCMF and Gadgetbridge do not.

## Who supports it
- Nothing X: yes (Flutter app, `NtQuickReplyProxy`, `QuickReplyPacket`, `quickReplyProtocol`,
  `onQuickReplyListReceived`, `trySetQuickReplyList`). The logic is in compiled Dart (`libapp.so`).
- Gadgetbridge (`CmfWatchProSupport`): `onSetCannedMessages` is an empty method. No support.
- reCMF 0.2.453: no quick-reply code. Notification payload is only
  `[icon][0][time u32 BE][title len][title][body]` (`WatchNotification.toPayload`), with no id.
  Command table is `dev.recmf.protocol.CmfCommand` (cmd1, cmd2); `APP_NOTIFICATION` = (0x65, 1).
  `CmfCodec.encode(command, bytes)` already does chunking and encryption.

## Watch firmware (JX402 1.0.0.73, app.bin base 0x10000000, Thumb-2)
Strings: `quick_reply_list_sync`, `quick_reply_cmd`, `ux2sys_get_quick_reply_list`,
`_user_reply_click_event_handler`, `_default_reply_click_event_handler`.
Command ids seen (phone -> watch 0x90xx, watch -> phone 0xA0xx):
- 0x9073 / 0xA073: quick-reply list. First payload byte 0 = "send me your list"
  (watch answers with 0xA073 chunks of 200 bytes); first byte 1 = set list (chunked).
  List payload: `[count (max 10)] then per entry [id u8][len u16 LE][text bytes, max 420]`.
  The watch keeps 10 entries of 424 bytes (4 header + 420 text).
- 0xA06E: watch -> phone, "send this reply" (built at 0x100d1a9c, function 0x100d1980).
  Looks up a stored notification record (10 records x 252 bytes, key byte at +12, a
  further byte at +13, a u32 BE id at +16, name string at +20, 60 bytes), then sends
  `[1][rec+13][0][id u32 BE][len][name...][text...]`, chunked.
- 0x906E: phone -> watch, result of the reply. First byte 0 = shows success box (0x119?),
  non-zero = fail box (0x11a?).
- Unknown yet: which phone->watch notification command fills the 252-byte records
  (reCMF's 0x65/1 payload has no id), and how the watch decides to show the Reply button.

## Open questions / next steps
1. Find the firmware handler that writes the 252-byte records, learn its payload
   (id field, reply-capable flag).
2. Confirm the exact 0xA06E layout and chunk header by reading 0x100cf078 (the sender).
3. Decide the phone side: patch reCMF (re-signed, data backup + restore) or another route.
Backup of reCMF data, taken before any patch: `/home/ihjas/miatoll-work/backups/` (not in git).


## Status: working (patched reCMF)

Built by `recmf-patch/build.py WORKDIR` (needs baksmali/smali 2.5.2 jars in WORKDIR/tools,
`apk/recmf.apk`). It patches reCMF 0.2.453 and signs with our own key (`recmf-patch/key.p12`,
not in git). The helper class is `recmf-patch/java/qr/QR.java` (reflection only).

What it does:
- Adds enum commands `QUICK_REPLY_LIST_SET` (0x9073) and `QUICK_REPLY_RESULT` (0x906E).
- Sends the reply list on every new connection and whenever `files/quick_replies.txt` changes.
  Every chunk's plaintext must start with the byte 1 (the watch skips it), so the payload is
  built per codec chunk: `(mtu-11)/16*16-5` bytes (219 at MTU 244). Count is capped at 10, each
  reply at 100 bytes.
- Sets bit 1 of notification payload byte 1 for messaging apps (icons 8..14). That is what
  makes the watch show the Reply button.
- The watch answers 0xA06E: `[1][flags][0][time u32 BE][nameLen][name][text]`. reCMF routes it as the
  "acknowledgement" of 0x906E, so the hook is in the Acknowledgement path of `CmfCodec.decode`.
  We find the live notification (title + time), fill its RemoteInput and fire the PendingIntent,
  then send 0x906E `[0 or 1][0]` (0 shows "sent successfully").
- `NotificationRelay` forwarded a notification key only once, so later messages in the same chat
  were dropped until it was dismissed. `dedupeKey` makes it key + `when` + text.

Install notes:
- First install needs a full uninstall (signature changes). That deletes the app's keystore
  key and gives a new uid, so the old data cannot be reused: clear data and pair again.
  Later updates install in place (`pm install -r`), data and pairing are kept.
- After a reinstall re-allow notification access: `cmd notification allow_listener
  dev.recmf.debug/dev.recmf.notifications.NotificationRelay`, and the battery exemption.
- `recmf-patch/ksmove/` moves a keystore entry between uids (not needed after all).

Editing replies: Tap Macros has a "Watch quick replies" card (writes the file as root).

## Reply sets (dial 00)
`quick_replies.txt` holds up to 100 replies (10 sets of 10; starter list in
`recmf-patch/default_replies.txt`). `files/qr_set` is the active set (0-9). The patch sends only the
active ten, and re-sends when either file changes. Dialling `00` on the watch runs
`Redirect.SWITCH_REPLIES` (Call Toggles): it advances `qr_set` (wrapping) and ends the call.
Tap Macros edits all 100 and shows which set is on the watch.

## Saved phrases (dial 000 + code)
Tap Macros keeps `files/phrases.txt` (`code=text`). `Redirect` greps it as root and writes the text to `qr_first` like a typed word.
