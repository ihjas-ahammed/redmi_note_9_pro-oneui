# Notes for the next AI session

Start with `README.md`; then `cmfwatch/CLAUDE.md` (watch), `app-volume/README.md`, `dualboot/README.md` (Cheip OS beside One UI).
Work on `main`, never on a branch. Save and push at the end of every round. This repository is public: no private data in it.

## Private files needed for the work

They are saved in **Ihjas's Google Drive**, folder **"Redmi Note 9 Pro Max dev kit (Ihjas)"**. If a session has lost them, take them from there
(Drive connector, or ask Ihjas):
- `redmi-dev-kit-<date>.zip`: signing keys of App Volume, Muse Watch, Tap Macros and Call Toggles, the phone's camera files for
  `dualboot/camera-tables.py`, the kernel settings and login password of the Cheip OS image. Its `README.txt` says where each goes.
- `orangefox-recovery.img.gz.part00` to `part08`: the recovery from before Cheip OS. `cat *.part* | gunzip > recovery.img`, SHA-256 starts `f868a7f38288baef`.

An app signed with another key can't update the installed one, so never make new keys for these. The keys are also on the phone in
`/data/local/tmp/*-key/`, the recovery in `/data/cheip/orangefox.img`. When one of these files changes, put the new version in that folder too.
