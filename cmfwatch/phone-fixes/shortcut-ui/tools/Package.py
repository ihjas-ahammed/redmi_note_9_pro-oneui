"""Rebuild a local development copy, preserving original resources and native libraries."""
import sys
from pathlib import Path
from zipfile import ZipFile

out = Path(sys.argv[1])
with ZipFile(out/'incall.apk') as stock, ZipFile(out/'unsigned.apk','w') as test:
    for entry in stock.infolist():
        if entry.filename.startswith('META-INF/') and entry.filename.endswith(('.RSA','.SF','.MF')):
            continue
        contents = (out/'ui.dex').read_bytes() if entry.filename == 'classes2.dex' else stock.read(entry)
        test.writestr(entry,contents)
