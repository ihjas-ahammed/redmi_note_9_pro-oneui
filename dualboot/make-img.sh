#!/system/bin/sh
# grow-img.sh makes it bigger later. Run as root in One UI, with BUILD/pack/rd/bin/blocks in /data/local/tmp. Makes /data/cheip/data.img, 10 GB, ext4, at fixed places on the partition, and
# proves it. The partition is only read here.
# mke2fs runs on another file: on this one it would let f2fs move blocks (fallocate with zeroes).
D=/data/cheip; I=$D/data.img; T=/data/local/tmp/mk; B=/data/local/tmp/blocks; R=/dev/block/sda18; mkdir -p $T
[ ! -e $I ] || { echo "there is one already"; exit 1; }
truncate -s 10737418240 $T/e
mke2fs -q -t ext4 -F -b 4096 -m 0 -L cheip-data -O ^metadata_csum_seed,^orphan_file -E nodiscard,lazy_itable_init=0,lazy_journal_init=0 $T/e 2621440
touch $I; chmod 600 $I; $B pin $I; fallocate -l 10737418240 $I || exit 1
dd if=$T/e of=$I bs=4M conv=notrunc,fsync 2>&1 | tail -1; sync
$B map $I > $T/m || exit 1
p=$(wc -l < $T/m); head -c $((p * 8192)) /dev/urandom > $T/r; rm -f $T/o $T/b
places() { while read at len from; do echo $((at / 8)) $((from / 8)); echo $(((at + len) / 8 - 1)) $(((from + len) / 8 - 1)); done < $T/m; }
places > $T/p; one() { dd bs=4096 count=1 conv=notrunc "$@" 2>/dev/null; }
n=0; while read f r; do one if=$I skip=$f >> $T/o; one if=$T/r of=$I skip=$n seek=$f; n=$((n + 1)); done < $T/p; sync
while read f r; do one if=$R skip=$r iflag=direct >> $T/b; done < $T/p
cmp $T/r $T/b && echo "the partition holds what the file holds, at $n places" || echo "MAP IS WRONG"
n=0; while read f r; do one if=$T/o of=$I skip=$n seek=$f; n=$((n + 1)); done < $T/p; sync
$B map $I | cmp - $T/m && echo "map unchanged"
cmp $T/e $I && echo "file system copied right"
rm -r $T; ls -la $I; echo MADE
