# Restore

Private: this zip holds account names, app signing keys and this phone's IMEI data. It works only on the phone it came from.

Unzip on the phone (`unzip miatoll-restore.zip -d /data/local/tmp/restore`), then as root: `cd` there.

| Step | Command | Where |
|---|---|---|
| Check the files | `sh restore.sh check` | anywhere |
| Kernel and boot fixes | `sh restore.sh flash boot` | phone or recovery |
| OrangeFox | `sh restore.sh flash recovery` | phone or recovery |
| Camera, VoLTE, tweak partitions | `sh restore.sh extras` | OrangeFox only |
| Google logins (restarts the phone) | `sh restore.sh accounts` | booted phone |
| Our apps, their data, keys | `sh restore.sh own` | booted phone |
| ROM settings, disabled apps | `sh restore.sh settings` | booted phone |

From a PC with fastboot: `fastboot flash boot partitions/boot.img`, the same for `recovery`.

- **Accounts:** `accounts` puts the saved logins back. Same phone and same ROM only, and **never tested**: if Google asks you to sign in again, the addresses are in `apps/google-accounts.txt`.
- **Apps:** open `apps/apps.html` and tap each link. `apps/apps.txt` is the plain list.
- **Settings:** `apps/settings-*.txt` are for looking things up, not applied in bulk.
- **The ROM itself is not here.** Flash the One UI port first, then use this.
- **Never restore `persist`, `modemst*`, `fsg` or `misc` unless the phone lost its IMEI or sensors**, and only by hand.

App data other than ours and your files (WhatsApp, photos) are not in this zip.
