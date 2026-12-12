# runs on phone: build wpa_supplicant.conf from Android's saved networks (passwords stay on device)
f=/data/misc/apexdata/com.android.wifi/WifiConfigStore.xml
out=/cache/wifiadb/wpa_supplicant.conf
echo "ctrl_interface=/tmp/wpa" > $out
echo "update_config=0" >> $out
sed -n -e 's/.*<string name="SSID">&quot;\(.*\)&quot;<\/string>.*/S\1/p' -e 's/.*<string name="PreSharedKey">&quot;\(.*\)&quot;<\/string>.*/P\1/p' -e 's/.*<null name="PreSharedKey" \/>.*/N/p' $f |
while IFS= read -r l; do
  case "$l" in
    S*) ssid="${l#S}";;
    P*) printf 'network={\n\tssid="%s"\n\tpsk="%s"\n\tkey_mgmt=WPA-PSK\n}\n' "$ssid" "${l#P}" >> $out;;
    N)  printf 'network={\n\tssid="%s"\n\tkey_mgmt=NONE\n\tpriority=-1\n}\n' "$ssid" >> $out;;
  esac
done
chmod 600 $out
grep -c "network={" $out; grep ssid $out
