# Notes for the next AI session

Start with `README.md`; then `cmfwatch/CLAUDE.md` (watch), `app-volume/README.md`, `dualboot/README.md` (Cheip OS beside One UI).
Work on `main`, never on a branch. Save and push at the end of every round. This repository is public: no private data in it.

**Watch numbers:** check every dial code on the phone without calling before you name it to him; under 10 digits only emergency numbers may ever become a call
(`cmfwatch/CLAUDE.md`, "Numbers dialled on the watch").

## Private files needed for the work

They are **on the phone itself**, readable by root only: look there first (adb over Tailscale, `adb root`), not in Google Drive.
- `/data/redmi-dev-kit/`: signing keys of App Volume, Muse Watch, Tap Macros and Call Toggles, the phone's camera files for
  `dualboot/camera-tables.py`, the kernel settings and login password of the Cheip OS image, the SSH key for Cheip OS. Its `README.txt` says what each is.
- `/data/cheip/orangefox.img`: the recovery from before Cheip OS, SHA-256 starts `f868a7f38288baef`. `/data/cheip/remote/`: Cheip's login for remote help.

An app signed with another key can't update the installed one, so never make new keys for these. When one of these files changes, put the new version
in that folder too. If the phone was wiped: an older copy (30 Dec 2026, without the SSH key) is in Ihjas's Google Drive, folder "Redmi Note 9 Pro Max
dev kit (Ihjas)", with the recovery in parts (`cat *.part* | gunzip`).
