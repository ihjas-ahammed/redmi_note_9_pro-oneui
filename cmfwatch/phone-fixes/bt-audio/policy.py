"""Add the Redmi's software stereo outputs to the existing watch SCO policy."""
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

base = Path(__file__).resolve().parents[2] / "muse-bridge/audio/test.xml"
source = base.read_text()
# Policy 7.1 uses space-separated sampling rates. The vendor include is
# formatted for an older policy and also adds unrelated hearing aid routes.
module = ET.Element("module", name="bluetooth", halVersion="2.0")
mix = ET.SubElement(module, "mixPorts")
ET.SubElement(mix, "mixPort", name="a2dp output", role="source")
devices = ET.SubElement(module, "devicePorts")
routes = ET.SubElement(module, "routes")
for label, suffix in [("Out", ""), ("Headphones", "_HEADPHONES"), ("Speaker", "_SPEAKER")]:
    name = "BT A2DP " + label
    port = ET.SubElement(devices, "devicePort", tagName=name, role="sink",
                         type="AUDIO_DEVICE_OUT_BLUETOOTH_A2DP" + suffix)
    ET.SubElement(port, "profile", name="", format="AUDIO_FORMAT_PCM_16_BIT",
                  samplingRates="44100 48000 88200 96000", channelMasks="AUDIO_CHANNEL_OUT_STEREO")
    ET.SubElement(routes, "route", type="mix", sink=name, sources="a2dp output")
ET.indent(module, "    ", level=2)
end = "    </modules>"
assert source.count(end) == 1 and "AUDIO_DEVICE_OUT_BLUETOOTH_A2DP" not in source
policy = source.replace(end, "        " + ET.tostring(module, encoding="unicode") + "\n" + end)
assert len(ET.fromstring(policy).findall("./modules/module[@name='bluetooth']/routes/route")) == 3
Path(sys.argv[1]).write_text(policy)
