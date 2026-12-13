#!/bin/bash
# waits for toolchain download, then runs the project's own buildci.sh unchanged
T=/home/ihjas/miatoll-work/toolchain
until grep -q "GCC-OK" $T/dl.log 2>/dev/null; do
  grep -q "curl: (" $T/dl.log && { echo "BUILD-EXIT=DOWNLOAD-FAILED" > build.status; exit 1; }
  sleep 10; done
cd /home/ihjas/miatoll-work/kernel-src/potato/src
date +%H:%M:%S > ../build.start
CLANG_DIR=$T/foxe GCC32_DIR=$T/fgcc KBUILD_BUILD_USER=standalone KBUILD_BUILD_HOST=xyz bash buildci.sh > ../build.log 2>&1
echo "BUILD-EXIT=$?" > ../build.status
