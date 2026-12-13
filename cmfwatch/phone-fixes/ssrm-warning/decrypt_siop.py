#!/usr/bin/env python3
"""Decrypt the SIOP/SSRM policy assets inside Samsung's SDHMS app (com.sec.android.sdhms).

usage: decrypt_siop.py <asset-file> <policy-name> [out.xml]
  <policy-name> is the value of SEC_FLOATING_FEATURE_SYSTEM_CONFIG_SIOP_POLICY_FILENAME in
  /system/etc/floating_feature.xml (on this ROM: siop_dm1q_sm8550 = Galaxy S23).
Scheme (from SDHMS n5.a0): AES-256-CBC/PKCS5, key = SHA-256(policy-name), first 16 bytes = IV.
Needs the 'cryptography' package. Decrypted files are Samsung's; do not commit them.
"""
import hashlib, sys
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.primitives import padding
src, name = sys.argv[1], sys.argv[2]
out = sys.argv[3] if len(sys.argv) > 3 else src + '.xml'
d = open(src, 'rb').read()
dec = Cipher(algorithms.AES(hashlib.sha256(name.encode()).digest()), modes.CBC(d[:16])).decryptor()
pt = dec.update(d[16:]) + dec.finalize()
u = padding.PKCS7(128).unpadder(); pt = u.update(pt) + u.finalize()
open(out, 'wb').write(pt); print('wrote', out, len(pt), 'bytes')
