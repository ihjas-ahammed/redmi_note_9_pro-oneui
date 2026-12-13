from pathlib import Path
import re,xml.etree.ElementTree as ET
s=Path('stock.xml').read_text()
for pattern in [r' +<devicePort role="sink" tagName="Bt Sco All"[^>]*>.*?</devicePort>',r' +<route sink="Bt Sco All"[^>]*/>']:
    old,=re.findall(pattern,s,re.S)
    new=old.replace('Bt Sco All','Bt Sco Generic').replace('AUDIO_DEVICE_OUT_BLUETOOTH_SCO_HEADSET','AUDIO_DEVICE_OUT_BLUETOOTH_SCO')
    s=s.replace(old,old+'\n'+new)
ET.fromstring(s)
Path('test.xml').write_text(s)
