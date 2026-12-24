#!/usr/bin/env python3
"""Look for two merge mistakes seen in custom-ROM kernels. Reads source only.
usage: kernel-lint.py KERNEL_SOURCE_DIR     exit 1 if something is found"""
import collections, os, re, sys
root = sys.argv[1]; bad = 0
read = lambda p: open(os.path.join(root, p), errors='replace').read()

flags = collections.defaultdict(list)
for name, val in re.findall(r'^#define\s+(PF_\w+)\s+(0x[0-9a-fA-F]+)', read('include/linux/sched.h'), re.M):
    flags[int(val, 16)].append(name)
for v, names in sorted(flags.items()):
    if len(names) > 1:
        bad += 1; print('[!] include/linux/sched.h: task flag 0x%08x is shared by %s' % (v, ', '.join(names)))
        if 'PF_MEMSTALL' in names: print('    threads with the other flag count as stalled on memory: PSI and lmkd misbehave')
print('    free bits: ' + ' '.join('0x%08x' % (1 << b) for b in range(32) if 1 << b not in flags))

src = read('mm/vmalloc.c')
body = lambda fn: (re.search(r'^static void \*?%s\(.*?^}' % fn, src, re.M | re.S) or [''])[0]
for lock in ('mutex', 'spin', 'read'):
    a = set(re.findall(r'\b%s_lock\(&(\w+)\)' % lock, body('s_start'))); b = set(re.findall(r'\b%s_unlock\(&(\w+)\)' % lock, body('s_stop')))
    for l in sorted(a - b):
        bad += 1; print('[!] mm/vmalloc.c: s_start() takes %s, s_stop() never releases it: reading /proc/vmallocinfo hangs' % l)
print('%d problem(s) found' % bad if bad else 'no known problems found')
sys.exit(bool(bad))
