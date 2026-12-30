#!/system/bin/sh
# Run as root in One UI: grow-img.sh GB. Makes data.img bigger at its end. What is in it stays where it is, and that is checked: its places on
# the partition and all its bytes. Cheip's start then makes the file system as big (init, more_room). One UI never writes to the old part.
D=/data/cheip; I=$D/data.img; T=/data/local/tmp/grow; B=/data/local/tmp/blocks; R=/dev/block/sda18; mkdir -p $T
# in MB: this shell counts to 2^31 only
old=$(echo "$(stat -c %s $I) / 1048576" | bc); new=$(($1 * 1024)); [ $new -gt $old ] || { echo "it has $old MB already"; exit 1; }
[ "$(stat -c %s $I)" = "$(echo "$old * 1048576" | bc)" ] || { echo "not a whole number of MB"; exit 1; }
[ $(($(stat -f -c %a /data) / 256)) -gt $((new - old + 10240)) ] || { echo "not enough room on the phone"; exit 1; }
sum() { dd if=$I bs=4M count=$((old / 4)) 2>/dev/null | sha256sum | cut -c1-64; }
$B map $I > $T/before || exit 1; a=$(sum)
fallocate -o ${old}M -l $((new - old))M $I || exit 1; sync
$B map $I > $T/after || exit 1; [ "$(sum)" = $a ] && echo "every old byte is the same" || { echo "OLD PART CHANGED"; exit 1; }
n=$(wc -l < $T/before); s=$((old * 2048))
[ "$(head -n $((n - 1)) $T/before)" = "$(head -n $((n - 1)) $T/after)" ] && [ "$(sed -n ${n}p $T/before | cut -d' ' -f1,3)" = "$(sed -n ${n}p $T/after | cut -d' ' -f1,3)" ] && echo "the old part did not move" || { echo "OLD PART MOVED"; exit 1; }
# the new part: a mark in the first and last block of every piece, read back from the partition itself
while read at len from; do
  end=$((at + len)); [ $end -gt $s ] || continue
  [ $at -ge $s ] || { from=$((from + s - at)); at=$s; }
  echo $((at / 8)) $((from / 8)); echo $((end / 8 - 1)) $((from / 8 + (end - at) / 8 - 1))
done < $T/after > $T/p
m=$(wc -l < $T/p); head -c $((m * 4096)) /dev/urandom > $T/r; rm -f $T/b
i=0; while read f r; do dd if=$T/r of=$I bs=4096 count=1 conv=notrunc skip=$i seek=$f 2>/dev/null; i=$((i + 1)); done < $T/p; sync
while read f r; do dd if=$R bs=4096 count=1 skip=$r iflag=direct 2>/dev/null >> $T/b; done < $T/p
cmp $T/r $T/b && echo "the partition holds what the file holds, at $m new places" || { echo "MAP IS WRONG"; exit 1; }
while read f r; do dd if=/dev/zero of=$I bs=4096 count=1 conv=notrunc seek=$f 2>/dev/null; done < $T/p; sync
$B map $I | cmp - $T/after && echo "map unchanged"
rm -r $T; ls -la $I; echo GROWN
