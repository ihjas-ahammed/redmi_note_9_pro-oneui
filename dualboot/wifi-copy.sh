#!/system/bin/sh
# Runs on the phone as root: copies One UI's saved Wi-Fi networks to /data/cheip/wifi, where Cheip reads them at each start.
# One UI's own list is encrypted, this copy is not: only root can read it, and the passwords never leave the phone.
f=/data/misc/apexdata/com.android.wifi/WifiConfigStore.xml; d=/data/cheip/wifi
umask 077; rm -rf $d; mkdir -p $d; n=0
plain() { sed -e 's/&quot;/"/g; s/&apos;/'"'"'/g; s/&#39;/'"'"'/g; s/&lt;/</g; s/&gt;/>/g; s/&amp;/\&/g; s/\\/\\\\/g; s/^ /\\s/; s/;/\\;/g'; }
sed -n -e 's/.*<string name="SSID">&quot;\(.*\)&quot;<\/string>.*/S\1/p' -e 's/.*<string name="PreSharedKey">&quot;\(.*\)&quot;<\/string>.*/P\1/p' -e 's/.*<null name="PreSharedKey" \/>.*/N/p' $f |
while IFS= read -r l; do
  case "$l" in S*) ssid=$(echo "${l#S}" | plain); continue ;; esac
  n=$((n + 1)); o=$d/$n.nmconnection
  printf '[connection]\nid=%s\ntype=wifi\n' "$ssid" > $o
  [ "$l" = N ] && printf 'autoconnect-priority=-1\n' >> $o # open networks last
  printf '\n[wifi]\nmode=infrastructure\nssid=%s\n' "$ssid" >> $o
  [ "$l" = N ] || printf '\n[wifi-security]\nkey-mgmt=wpa-psk\npsk=%s\n' "$(echo "${l#P}" | sed 's/&quot;/"/g; s/&apos;/'"'"'/g; s/&#39;/'"'"'/g; s/&lt;/</g; s/&gt;/>/g; s/&amp;/\&/g; s/\\/\\\\/g; s/^ /\\s/')" >> $o
done
sync; echo "$(ls $d | wc -l) networks"
