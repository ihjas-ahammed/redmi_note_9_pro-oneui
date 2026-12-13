#!/bin/bash
# build Pastel Stack: assets -> bin -> thumbnail -> bin again (with thumbnail) -> previews
set -e
cd "$(dirname "$0")/../.."
F=faces/stack4; OUT=${1:-$F/PastelStack.bin}; P=${PREVIEW_DIR:-$F}
rm -rf $F/png; venv/bin/python -I $F/make_assets.py $ARGS >/dev/null
venv/bin/python -I tools/cmfface.py $F/spec.json $OUT >/dev/null
r(){ SAMPLE="$1" venv/bin/python -I tools/render.py $OUT $2 >/dev/null; }
r '{"02":0,"03":6,"05":0,"06":6,"0c":0,"0d":9,"15":3,"17":22,"18":5,"24":12,"1a":98,"19":1503,"25":30}' $P/p1.png
SAMPLE='{"02":0,"03":6,"05":0,"06":6,"0c":0,"0d":9,"17":22,"18":5}' venv/bin/python -I tools/render.py $OUT $P/a1.png --aod >/dev/null
venv/bin/python -I -c "from PIL import Image; Image.open('$P/p1.png').convert('RGB').resize((270,270), Image.LANCZOS).save('$F/thumb.png'); Image.open('$P/a1.png').convert('RGB').resize((270,270), Image.LANCZOS).save('$F/aod_thumb.png')"
venv/bin/python -I $F/make_assets.py $ARGS >/dev/null
venv/bin/python -I tools/cmfface.py $F/spec.json $OUT
r '{"02":0,"03":6,"05":0,"06":6,"0c":0,"0d":9,"15":3,"17":22,"18":5,"24":12,"1a":98,"19":1503,"25":30}' $P/p1.png
r '{"02":1,"03":2,"05":2,"06":3,"0c":5,"0d":8,"15":12,"17":31,"18":3,"24":100,"1a":182,"19":24680,"25":100}' $P/p2.png
r '{"02":1,"03":1,"05":1,"06":1,"0c":1,"0d":1,"15":5,"17":1,"18":0,"24":7,"1a":0,"19":0,"25":0}' $P/p3.png
SAMPLE='{"02":0,"03":6,"05":0,"06":6,"0c":0,"0d":9,"17":22,"18":5}' venv/bin/python -I tools/render.py $OUT $P/a1.png --aod >/dev/null
SAMPLE='{"02":1,"03":2,"05":2,"06":3,"0c":5,"0d":8,"17":31,"18":3}' venv/bin/python -I tools/render.py $OUT $P/a2.png --aod >/dev/null
venv/bin/python -I tools/render.py $OUT
